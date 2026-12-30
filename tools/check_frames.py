"""Offline QA only. Compare a result region against independent positive and negative frames."""
import argparse
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image
from maa.controller import CustomController
from maa.pipeline import JRecognitionType, JTemplateMatch
from maa.resource import Resource
from maa.tasker import Tasker
from maa.toolkit import Toolkit


class Offline(CustomController):
    """No device, inputs or screen capture. Frames are supplied to recognition directly."""
    def connect(self):
        return True

    def request_uuid(self):
        return "offline"

    def screencap(self):
        return None

    def reject(self, *args):
        return False

    start_app = stop_app = click = swipe = touch_down = touch_move = touch_up = reject
    click_key = input_text = key_down = key_up = reject


def check(args, work):
    x, y, w, h = args.region
    with Image.open(args.reference) as ref:
        if min(x, y) < 0 or min(w, h) < 1 or x + w > ref.width or y + h > ref.height:
            raise ValueError("Region outside reference frame")
        patch = ref.convert("RGB").crop((x, y, x + w, y + h))
        if all(low == high for low, high in patch.getextrema()):
            raise ValueError("Blank reference region")
        image = work / "bundle/image"
        image.mkdir(parents=True)
        patch.save(image / "expected.png")
        size = ref.size
    Toolkit.init_option(work)
    controller = Offline()
    resource = Resource()
    tasker = Tasker()
    if not controller.post_connection().wait().succeeded or not resource.post_bundle(image.parent).wait().succeeded:
        raise RuntimeError("Offline setup failed")
    if not tasker.bind(resource, controller):
        raise RuntimeError("Failed to bind offline tasker")
    rule = JTemplateMatch(template=["expected.png"], roi=(x, y, w, h), threshold=[args.threshold])
    passed = True
    for wanted, files in [(True, args.hit), (False, args.miss)]:
        for path in files:
            with Image.open(path) as frame:
                if frame.size != size:
                    raise ValueError("Use the same screen configuration")
                bgr = np.ascontiguousarray(np.asarray(frame.convert("RGB"))[:, :, ::-1])
            job = tasker.post_recognition(JRecognitionType.TemplateMatch, rule, bgr).wait()
            # A successful job may still have found nothing.
            if not job.succeeded:
                raise RuntimeError("Recognition failed")
            result = job.get().nodes[0].recognition
            if result is None:
                raise RuntimeError("Missing recognition result")
            print(path.name, "hit" if result.hit else "miss", "OK" if result.hit == wanted else "FAIL")
            passed &= wanted == result.hit
    return passed


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference", type=Path)
    parser.add_argument("--region", nargs=4, type=int, required=True, metavar=("X", "Y", "WIDTH", "HEIGHT"))
    parser.add_argument("--hit", nargs="+", type=Path, required=True)
    parser.add_argument("--miss", nargs="+", type=Path, required=True)
    parser.add_argument("--threshold", default=0.95, type=float)
    args = parser.parse_args()
    if not 0 < args.threshold <= 1:
        parser.error("Threshold must be in (0, 1]")
    groups = [{p.resolve() for p in files} for files in ([args.reference], args.hit, args.miss)]
    if sum(map(len, groups)) != len(set.union(*groups)):
        parser.error("Use distinct reference, hit and miss frames")
    with tempfile.TemporaryDirectory() as tmp:
        if not check(args, Path(tmp)):
            raise SystemExit("Frame expectations not met")
