from __future__ import annotations

import logging
from pathlib import Path

import cv2
import numpy as np

from app.config import settings

logger = logging.getLogger(__name__)

try:
    import insightface as _insightface_pkg
    from insightface.app import FaceAnalysis
except Exception as exc:  # pragma: no cover - import may fail in lightweight environments
    FaceAnalysis = None
    _insightface_pkg = None
    _insightface_import_error = exc
else:
    _insightface_import_error = None


class FaceRecognitionService:
    def __init__(self) -> None:
        self.engine = None
        self.use_fallback = False
        self.face_cascade = None
        self.employee_embeddings: dict[str, np.ndarray] = {}

    def initialize(self) -> None:
        self._load_face_engine()
        self._load_employee_embeddings()

    def _load_face_engine(self) -> None:
        self.use_fallback = False

        if FaceAnalysis is None:
            logger.warning("InsightFace not available: %s", _insightface_import_error)
            self._initialize_fallback_engine()
            return

        insightface_version = getattr(_insightface_pkg, "__version__", "unknown")
        if str(insightface_version).startswith("0.2"):
            logger.warning(
                "InsightFace %s is incompatible with buffalo/antelope packs in this setup; using fallback engine",
                insightface_version,
            )
            self._initialize_fallback_engine()
            return

        model_candidates = [settings.face_model_name, "antelopev2", "antelope", "buffalo_l"]
        tried = set()

        for model_name in model_candidates:
            if model_name in tried:
                continue
            tried.add(model_name)

            try:
                self.engine = FaceAnalysis(name=model_name, root=settings.face_model_root)
                ctx_id = 0 if settings.face_provider.lower() == "gpu" else -1
                self.engine.prepare(ctx_id=ctx_id, det_size=(settings.face_det_width, settings.face_det_height))
                logger.info("Face model initialized with model=%s", model_name)
                return
            except Exception:
                logger.exception("Failed to initialize InsightFace engine with model=%s", model_name)
                self.engine = None

        logger.error("InsightFace engine could not be initialized with any model candidate")
        self._initialize_fallback_engine()

    def _initialize_fallback_engine(self) -> None:
        cascade_path = cv2.data.haarcascades + "haarcascade_frontalface_default.xml"
        self.face_cascade = cv2.CascadeClassifier(cascade_path)
        if self.face_cascade.empty():
            logger.error("Fallback face detector could not be initialized")
            self.use_fallback = False
            return

        self.use_fallback = True
        logger.warning("Using OpenCV fallback face engine (reduced accuracy)")

    def is_ready(self) -> bool:
        return self.engine is not None or self.use_fallback

    def _compute_fallback_embedding(self, face_bgr: np.ndarray) -> np.ndarray:
        gray = cv2.cvtColor(face_bgr, cv2.COLOR_BGR2GRAY)
        resized = cv2.resize(gray, (64, 64), interpolation=cv2.INTER_AREA)
        embedding = resized.flatten().astype(np.float32)
        norm = np.linalg.norm(embedding)
        if norm > 0:
            embedding = embedding / norm
        return embedding

    def _detect_faces_fallback(self, image_bgr: np.ndarray) -> list[tuple[np.ndarray, list[float]]]:
        if self.face_cascade is None:
            return []

        gray = cv2.cvtColor(image_bgr, cv2.COLOR_BGR2GRAY)
        # Improve contrast for better detection in dim or uneven lighting.
        gray = cv2.equalizeHist(gray)

        detection_configs = [
            (1.1, 5, (60, 60)),
            (1.08, 4, (48, 48)),
            (1.05, 3, (36, 36)),
        ]

        faces = ()
        for scale_factor, min_neighbors, min_size in detection_configs:
            faces = self.face_cascade.detectMultiScale(
                gray,
                scaleFactor=scale_factor,
                minNeighbors=min_neighbors,
                minSize=min_size,
            )
            if len(faces) > 0:
                break

        output: list[tuple[np.ndarray, list[float]]] = []
        for x, y, w, h in faces:
            x1, y1 = max(0, x), max(0, y)
            x2, y2 = min(image_bgr.shape[1], x + w), min(image_bgr.shape[0], y + h)
            if x2 <= x1 or y2 <= y1:
                continue
            crop = image_bgr[y1:y2, x1:x2]
            if crop.size == 0:
                continue
            output.append((crop, [float(x1), float(y1), float(x2), float(y2)]))

        return output

    def _load_employee_embeddings(self) -> None:
        self.employee_embeddings.clear()
        embeddings_dir = settings.embeddings_path
        embeddings_dir.mkdir(parents=True, exist_ok=True)

        files = sorted(embeddings_dir.glob("*.npy"))
        for file_path in files:
            employee_id = file_path.stem
            try:
                embedding = np.load(str(file_path)).astype(np.float32)
                norm = np.linalg.norm(embedding)
                if norm > 0:
                    embedding = embedding / norm
                self.employee_embeddings[employee_id] = embedding
            except Exception:
                logger.exception("Could not load embedding file: %s", file_path)

        logger.info("Loaded %s employee embeddings", len(self.employee_embeddings))

    def register_embedding(self, employee_id: str, embedding: np.ndarray) -> Path:
        embedding = embedding.astype(np.float32)
        norm = np.linalg.norm(embedding)
        if norm > 0:
            embedding = embedding / norm

        output_path = settings.embeddings_path / f"{employee_id}.npy"
        np.save(str(output_path), embedding)
        self.employee_embeddings[employee_id] = embedding
        return output_path

    def register_employee_from_image(self, employee_id: str, image_bgr: np.ndarray) -> Path:
        if self.engine is None and not self.use_fallback:
            raise RuntimeError("Face engine is not available")

        if self.use_fallback:
            faces = self._detect_faces_fallback(image_bgr)
            if not faces:
                raise ValueError("No face detected in provided image")
            face_crop, _ = faces[0]
            embedding = self._compute_fallback_embedding(face_crop)
        else:
            faces = self.engine.get(image_bgr)
            if not faces:
                raise ValueError("No face detected in provided image")

            face = faces[0]
            embedding = getattr(face, "embedding", None)
            if embedding is None:
                raise ValueError("Could not extract face embedding")

            embedding = np.asarray(embedding, dtype=np.float32)

        return self.register_embedding(employee_id, embedding)

    @staticmethod
    def _cosine_similarity(a: np.ndarray, b: np.ndarray) -> float:
        denominator = (np.linalg.norm(a) * np.linalg.norm(b))
        if denominator == 0:
            return 0.0
        return float(np.dot(a, b) / denominator)

    def _match_employee(self, query_embedding: np.ndarray) -> tuple[str, float]:
        if not self.employee_embeddings:
            return "unknown", 0.0

        best_employee = "unknown"
        best_score = -1.0

        for employee_id, registered_embedding in self.employee_embeddings.items():
            score = self._cosine_similarity(query_embedding, registered_embedding)
            if score > best_score:
                best_score = score
                best_employee = employee_id

        if best_score < settings.face_match_threshold:
            return "unknown", max(best_score, 0.0)

        return best_employee, best_score

    def recognize_faces(self, image_bgr: np.ndarray) -> list[dict]:
        if self.engine is None and not self.use_fallback:
            return []

        if self.use_fallback:
            fallback_faces = self._detect_faces_fallback(image_bgr)
            output: list[dict] = []

            for face_crop, bbox in fallback_faces:
                embedding = self._compute_fallback_embedding(face_crop)
                employee_id, score = self._match_employee(embedding)
                output.append(
                    {
                        "employeeId": employee_id,
                        "confidence": float(max(min(score, 1.0), 0.0)),
                        "bbox": bbox,
                    }
                )

            return output

        faces = self.engine.get(image_bgr)
        output: list[dict] = []

        for face in faces:
            embedding = getattr(face, "embedding", None)
            if embedding is None:
                continue

            embedding = np.asarray(embedding, dtype=np.float32)
            norm = np.linalg.norm(embedding)
            if norm > 0:
                embedding = embedding / norm

            employee_id, score = self._match_employee(embedding)

            bbox = None
            if getattr(face, "bbox", None) is not None:
                bbox = [float(v) for v in face.bbox.tolist()]

            output.append(
                {
                    "employeeId": employee_id,
                    "confidence": float(max(min(score, 1.0), 0.0)),
                    "bbox": bbox,
                }
            )

        return output
