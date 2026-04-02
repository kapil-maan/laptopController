# main.py  (updated — add files router + lifecycle events)
import uvicorn
from contextlib import asynccontextmanager
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from routers import mouse, keyboard, system, media, screen, files
from utils.screen_capture import cleanup_capture


@asynccontextmanager
async def lifespan(app: FastAPI):
    # ── Startup ────────────────────────────────────────────────────────
    print("[Server] Initializing screen capture backend...")
    from utils.screen_capture import get_capture_instance
    get_capture_instance()  # Pre-initialize so first request is instant
    print("[Server] Ready!")
    yield
    # ── Shutdown ───────────────────────────────────────────────────────
    print("[Server] Releasing screen capture resources...")
    cleanup_capture()
    print("[Server] Shutdown complete.")


app = FastAPI(
    title="LaptopController",
    version="1.0.0",
    lifespan=lifespan
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

# ── Register all routers ───────────────────────────────────────────────
app.include_router(mouse.router)
app.include_router(keyboard.router)
app.include_router(system.router)
app.include_router(media.router)
app.include_router(screen.router)
app.include_router(files.router)   # ← was missing before


@app.get("/ping")
async def ping():
    return {"status": "online", "server": "LaptopController v1.0"}


if __name__ == "__main__":
    import socket
    from config import HOST, PORT

    hostname = socket.gethostname()
    local_ip = socket.gethostbyname(hostname)

    print("=" * 50)
    print("  LaptopController Server Starting...")
    print(f"  Local IP  : {local_ip}")
    print(f"  Port      : {PORT}")
    print(f"  URL       : http://{local_ip}:{PORT}")
    print(f"  API Docs  : http://{local_ip}:{PORT}/docs")
    print("=" * 50)

    uvicorn.run("main:app", host=HOST, port=PORT, reload=False)


# run this command inside laptop_server folder
# uvicorn main:app --host 0.0.0.0 --port 8765