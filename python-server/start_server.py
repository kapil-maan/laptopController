# #!/usr/bin/env python3
# """
# LaptopController Server — Quick Launcher
# Run this file directly: python start_server.py
# """
# import os
# import sys
# import socket
# import subprocess
# import secrets

# def get_local_ip():
#     try:
#         s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
#         s.connect(("8.8.8.8", 80))
#         ip = s.getsockname()[0]
#         s.close()
#         return ip
#     except Exception:
#         return socket.gethostbyname(socket.gethostname())

# def main():
#     token = os.environ.get("LAPTOP_CTRL_TOKEN")

#     if not token or token == "change-this-token-before-use":
#         # Auto-generate a token for convenience
#         token = secrets.token_urlsafe(16)
#         os.environ["LAPTOP_CTRL_TOKEN"] = token
#         print("\n⚠️  No token set. Generated a session token:")
#         print(f"   Token: {token}")
#         print("   (Set LAPTOP_CTRL_TOKEN env var to make it permanent)\n")

#     local_ip = get_local_ip()
#     port = int(os.environ.get("LAPTOP_CTRL_PORT", "8765"))

#     print("=" * 54)
#     print("  LaptopController Server")
#     print("=" * 54)
#     print(f"  IP Address : {local_ip}")
#     print(f"  Port       : {port}")
#     print(f"  Token      : {token}")
#     print(f"  API Docs   : http://{local_ip}:{port}/docs")
#     print("=" * 54)
#     print("\nEnter these details in the Android app to connect.\n")
#     print("Press Ctrl+C to stop the server.\n")

#     # Run the server
#     os.chdir(os.path.join(os.path.dirname(__file__), "laptop_server"))
#     import uvicorn
#     uvicorn.run("main:app", host="0.0.0.0", port=port, reload=False)

# if __name__ == "__main__":
#     main()

# run this command inside laptop_server folder
# uvicorn main:app --host 0.0.0.0 --port 8765


# !/usr/bin/env python3
"""
LaptopController Server — Quick Launcher
Run this file directly: python start_server.py
"""
import os
import sys
import socket
import subprocess
import secrets

def get_local_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("8.8.8.8", 80))
        ip = s.getsockname()[0]
        s.close()
        return ip
    except Exception:
        return socket.gethostbyname(socket.gethostname())

def main():
    # Force the token to be 'kapil' to match your config.py
    token = "kapil" 
    os.environ["LAPTOP_CTRL_TOKEN"] = token

    local_ip = get_local_ip()
    port = 8765

    print("=" * 54)
    print(f"  IP Address : {local_ip}")
    print(f"  Token      : {token}")
    print("=" * 54)

    # ... keep the rest of your path fix code here ...
    base_dir = os.path.dirname(os.path.abspath(__file__))
    server_dir = os.path.join(base_dir, "laptop_server")
    sys.path.insert(0, server_dir)
    os.chdir(server_dir)

    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=port, reload=False)

if __name__ == "__main__":
    main()



# run this command inside laptop_server folder
# uvicorn main:app --host 0.0.0.0 --port 8765