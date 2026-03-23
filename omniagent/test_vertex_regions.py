import json
import urllib.request
import urllib.error

from google.oauth2 import service_account
from google.auth.transport.requests import Request

creds_path = "/Users/rupesh/Omni/omniagent/loyal-polymer-259407-07636167dd02.json"
project_id = "loyal-polymer-259407"
regions = ["us-central1", "us-east4", "us-west1", "europe-west4", "asia-southeast1"]
model = "gemini-1.5-flash-001"

credentials = service_account.Credentials.from_service_account_file(
    creds_path, scopes=["https://www.googleapis.com/auth/cloud-platform"]
)
credentials.refresh(Request())
token = credentials.token

for location in regions:
    url = f"https://{location}-aiplatform.googleapis.com/v1/projects/{project_id}/locations/{location}/publishers/google/models/{model}:generateContent"
    data = {"contents": [{"role": "user", "parts": [{"text": "Hello"}]}]}
    req = urllib.request.Request(url, data=json.dumps(data).encode("utf-8"))
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Content-Type", "application/json")
    try:
        response = urllib.request.urlopen(req)
        print(f"✅ {location}: SUCCESS!")
    except urllib.error.HTTPError as e:
        print(f"❌ {location}: {e.code}")
