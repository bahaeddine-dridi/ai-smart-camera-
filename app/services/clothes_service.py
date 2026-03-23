from __future__ import annotations

import logging
from collections import Counter

import cv2
import numpy as np

from app.config import settings

logger = logging.getLogger(__name__)

try:
    from ultralytics import YOLO
except Exception as exc:  # pragma: no cover - import may fail in lightweight environments
    YOLO = None
    _yolo_import_error = exc
else:
    _yolo_import_error = None


class ClothesDetectionService:
    def __init__(self) -> None:
        self.model = None

    def initialize(self) -> None:
        if YOLO is None:
            logger.warning("Ultralytics YOLO not available: %s", _yolo_import_error)
            return

        try:
            self.model = YOLO(settings.yolo_model_path)
            logger.info("YOLO model loaded: %s", settings.yolo_model_path)
        except Exception:
            logger.exception("Failed to initialize YOLO model")
            self.model = None

    @staticmethod
    def _extract_torso(person_img: np.ndarray) -> np.ndarray:
        h, w = person_img.shape[:2]
        # Focus on central-lower torso to reduce face/skin/background contamination.
        top = int(h * 0.40)
        bottom = int(h * 0.90)
        left = int(w * 0.18)
        right = int(w * 0.82)
        return person_img[top:bottom, left:right]

    @staticmethod
    def get_dominant_color(image_bgr: np.ndarray) -> str:
        if image_bgr.size == 0:
            return "OTHER"

        hsv = cv2.cvtColor(image_bgr, cv2.COLOR_BGR2HSV)
        pixels = hsv.reshape(-1, 3)
        if pixels.size == 0:
            return "OTHER"

        h = pixels[:, 0].astype(np.float32)
        s = pixels[:, 1].astype(np.float32)
        v = pixels[:, 2].astype(np.float32)

        total = max(len(v), 1)

        dark_ratio = float(np.sum(v < 55)) / total
        if dark_ratio >= 0.48:
            return "BLACK"

        white_ratio = float(np.sum((v > 205) & (s < 35))) / total
        if white_ratio >= 0.50:
            return "WHITE"

        gray_ratio = float(np.sum((s < 38) & (v >= 55) & (v <= 205))) / total
        if gray_ratio >= 0.45:
            return "GRAY"

        chroma = (s > 45) & (v > 45)
        if np.sum(chroma) < 20:
            return "OTHER"

        hue = h[chroma]
        sat = s[chroma]
        val = v[chroma]
        mean_h = float(np.mean(hue))
        mean_s = float(np.mean(sat))
        mean_v = float(np.mean(val))

        if mean_h < 10 or mean_h >= 170:
            return "RED"
        if 10 <= mean_h < 22:
            return "BROWN" if mean_v < 140 else "ORANGE"
        if 22 <= mean_h < 35:
            return "YELLOW"
        if 35 <= mean_h < 85:
            return "GREEN"
        if 85 <= mean_h < 130:
            return "BLUE"
        if 130 <= mean_h < 160:
            return "PURPLE"
        if 160 <= mean_h < 170:
            return "PINK" if mean_s > 60 else "RED"

        return "OTHER"

    def detect_clothes_colors(self, image_bgr: np.ndarray) -> tuple[Counter, int]:
        if self.model is None:
            return Counter(), 0

        results = self.model(image_bgr, conf=settings.yolo_conf_threshold, verbose=False)
        color_counts: Counter = Counter()
        total_persons = 0

        for result in results:
            for box in result.boxes:
                cls_id = int(box.cls[0])
                class_name = self.model.names.get(cls_id, str(cls_id))
                if class_name != "person":
                    continue

                total_persons += 1
                x1, y1, x2, y2 = map(int, box.xyxy[0].tolist())
                x1 = max(0, x1)
                y1 = max(0, y1)
                x2 = min(image_bgr.shape[1], x2)
                y2 = min(image_bgr.shape[0], y2)

                if x2 <= x1 or y2 <= y1:
                    continue

                person_img = image_bgr[y1:y2, x1:x2]
                if person_img.size == 0:
                    continue

                torso_img = self._extract_torso(person_img)
                if torso_img.size == 0:
                    continue

                color = self.get_dominant_color(torso_img)
                color_counts[color] += 1

        return color_counts, total_persons
