import os
import json
import urllib.request
import urllib.error
import subprocess
import sys

try:
    from google.oauth2 import service_account
    from google.auth.transport.requests import Request
except ImportError:
    subprocess.run([sys.executable, "-m", "pip", "install", "google-auth", "requests"], check=True)
    from google.oauth2 import service_account
    from google.auth.transport.requests import Request

creds_path = "/Users/rupesh/Omni/omniagent/loyal-polymer-259407-07636167dd02.json"
project_id = "loyal-polymer-259407"
location = "us-central1"

try:
    credentials = service_account.Credentials.from_service_account_file(
        creds_path, scopes=["https://www.googleapis.com/auth/cloud-platform"]
    )
    credentials.refresh(Request())
    token = credentials.token

    model = "gemini-2.5-flash"
    url = f"https://{location}-aiplatform.googleapis.com/v1/projects/{project_id}/locations/{location}/publishers/google/models/{model}:generateContent"

    data = {
        "contents": [{"role": "user", "parts": [{"text": "Hello"}]}]
    }
    req = urllib.request.Request(url, data=json.dumps(data).encode("utf-8"))
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Content-Type", "application/json")

    response = urllib.request.urlopen(req)
    print("Success:", response.read().decode("utf-8"))
except urllib.error.HTTPError as e:
    print(f"HTTP Error {e.code}: {e.read().decode('utf-8')}")
except Exception as ex:
    print(f"Error: {ex}")
