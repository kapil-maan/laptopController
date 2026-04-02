# utils/screen_capture.py
import io
import time
import threading
import platform
from PIL import Image

# Platform-specific screen capture
if platform.system() == "Windows":
    try:
        import dxcam  # Fastest on Windows (DirectX)
        HAS_DXCAM = True
    except ImportError:
        HAS_DXCAM = False
else:
    HAS_DXCAM = False

try:
    from mss import mss  # Cross-platform, faster than PIL ImageGrab
    HAS_MSS = True
except ImportError:
    HAS_MSS = False


class ScreenCapture:
    """
    Best available screen capture method per platform:
    Priority: dxcam (Win) > mss (all) > PIL ImageGrab (fallback)
    """

    def __init__(self):
        self._lock = threading.Lock()
        self._mss_instance = None
        self._dxcam_camera = None
        self._init_capture_backend()

    def _init_capture_backend(self):
        """Initialize the best available backend once"""
        if HAS_DXCAM:
            try:
                self._dxcam_camera = dxcam.create(output_color="RGB")
                print("[ScreenCapture] Using dxcam (DirectX) — fastest on Windows")
                return
            except Exception as e:
                print(f"[ScreenCapture] dxcam init failed: {e}")

        if HAS_MSS:
            try:
                self._mss_instance = mss()
                print("[ScreenCapture] Using mss — cross-platform fast capture")
                return
            except Exception as e:
                print(f"[ScreenCapture] mss init failed: {e}")

        print("[ScreenCapture] Using PIL ImageGrab — fallback mode")

    def capture_raw(self) -> Image.Image:
        """
        Capture full screen and return as PIL Image (RGB).
        Uses the best available backend.
        """
        with self._lock:
            # ── Method 1: dxcam (Windows only, DirectX based) ──────────
            if self._dxcam_camera is not None:
                try:
                    frame = self._dxcam_camera.grab()
                    if frame is not None:
                        return Image.fromarray(frame)
                except Exception as e:
                    print(f"[ScreenCapture] dxcam grab failed: {e}")
                    # Fall through to next method

            # ── Method 2: mss (cross-platform) ─────────────────────────
            if self._mss_instance is not None:
                try:
                    monitor = self._mss_instance.monitors[1]  # Primary monitor
                    screenshot = self._mss_instance.grab(monitor)
                    img = Image.frombytes(
                        "RGB",
                        (screenshot.width, screenshot.height),
                        screenshot.rgb
                    )
                    return img
                except Exception as e:
                    print(f"[ScreenCapture] mss grab failed: {e}")
                    # Fall through to fallback

            # ── Method 3: PIL ImageGrab (fallback) ─────────────────────
            from PIL import ImageGrab
            screenshot = ImageGrab.grab(all_screens=False)
            return screenshot.convert("RGB")

    def capture_to_jpeg(
        self,
        quality: int = 60,
        scale: float = 0.5,
        grayscale: bool = False
    ) -> bytes:
        """
        Capture screen and return JPEG bytes.

        Args:
            quality:   JPEG quality 10–95
            scale:     Scale factor for resolution (0.1 to 1.0)
            grayscale: Convert to grayscale (saves more bandwidth)

        Returns:
            bytes: Raw JPEG data
        """
        img = self.capture_raw()

        # ── Scale down ─────────────────────────────────────────────────
        if scale != 1.0:
            new_w = int(img.width * scale)
            new_h = int(img.height * scale)
            img = img.resize((new_w, new_h), Image.LANCZOS)

        # ── Optional grayscale ─────────────────────────────────────────
        if grayscale:
            img = img.convert("L")

        # ── Encode to JPEG ─────────────────────────────────────────────
        buffer = io.BytesIO()
        img.save(
            buffer,
            format="JPEG",
            quality=quality,
            optimize=True,
            progressive=True
        )
        return buffer.getvalue()

    def capture_to_png(self, scale: float = 1.0) -> bytes:
        """
        Capture screen and return PNG bytes (lossless, larger).
        Used for high-quality single screenshots.
        """
        img = self.capture_raw()

        if scale != 1.0:
            new_w = int(img.width * scale)
            new_h = int(img.height * scale)
            img = img.resize((new_w, new_h), Image.LANCZOS)

        buffer = io.BytesIO()
        img.save(buffer, format="PNG", optimize=True)
        return buffer.getvalue()

    def get_resolution(self) -> dict:
        """Return screen resolution without capturing"""
        if HAS_MSS and self._mss_instance:
            monitor = self._mss_instance.monitors[1]
            return {
                "width": monitor["width"],
                "height": monitor["height"]
            }
        # Fallback using pyautogui
        import pyautogui
        w, h = pyautogui.size()
        return {"width": w, "height": h}

    def get_monitor_count(self) -> int:
        """Return number of connected monitors"""
        if HAS_MSS and self._mss_instance:
            # monitors[0] is the virtual full screen, rest are real monitors
            return len(self._mss_instance.monitors) - 1
        return 1

    def get_all_monitors(self) -> list:
        """Return info about all connected monitors"""
        if HAS_MSS and self._mss_instance:
            monitors = []
            for i, m in enumerate(self._mss_instance.monitors[1:], start=1):
                monitors.append({
                    "index": i,
                    "left": m["left"],
                    "top": m["top"],
                    "width": m["width"],
                    "height": m["height"]
                })
            return monitors
        w, h = self.get_resolution().values()
        return [{"index": 1, "left": 0, "top": 0, "width": w, "height": h}]

    def capture_region(
        self,
        x: int,
        y: int,
        width: int,
        height: int,
        quality: int = 80
    ) -> bytes:
        """
        Capture a specific region of the screen.
        Useful for zoomed-in view.
        """
        img = self.capture_raw()
        region = img.crop((x, y, x + width, y + height))

        buffer = io.BytesIO()
        region.save(buffer, format="JPEG", quality=quality, optimize=True)
        return buffer.getvalue()

    def cleanup(self):
        """Release capture resources"""
        if self._dxcam_camera is not None:
            try:
                del self._dxcam_camera
            except Exception:
                pass

        if self._mss_instance is not None:
            try:
                self._mss_instance.close()
            except Exception:
                pass


# ── Singleton instance (shared across all routes) ──────────────────────
_capture_instance: ScreenCapture | None = None


def get_capture_instance() -> ScreenCapture:
    """
    Returns the shared ScreenCapture singleton.
    Call this from routers to avoid creating multiple capture backends.
    """
    global _capture_instance
    if _capture_instance is None:
        _capture_instance = ScreenCapture()
    return _capture_instance


def cleanup_capture():
    """Call on server shutdown to release resources"""
    global _capture_instance
    if _capture_instance is not None:
        _capture_instance.cleanup()
        _capture_instance = None