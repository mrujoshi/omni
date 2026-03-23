import os
import json
import urllib.request
import time
import subprocess

creds_path = "/Users/rupesh/Omni/omniagent/loyal-polymer-259407-07636167dd02.json"

if not os.path.exists(creds_path):
    print("Credentials file not found.")
    exit(1)

with open(creds_path, 'r') as f:
    creds = json.load(f)

if 'type' not in creds:
    print("Invalid credentials format.")
    exit(1)

print(f"Credentials type: {creds['type']}")
if creds['type'] == 'service_account':
    print(f"Client email: {creds['client_email']}")

