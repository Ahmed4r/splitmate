# Scan a receipt locally

Start Docker Desktop and the usual SplitMate PostgreSQL database. Use JDK 21.
Run these commands in PowerShell from backend/splitmate. Stop any previous
Spring instance on port 8080 first.

The bundled Compose file builds the upstream bhimrazy/receipt-ocr FastAPI app
at a fixed revision. The provider receives the image and may bill your account.
Use a synthetic receipt for testing. Keep keys out of Git and Postman.

```powershell
$env:OPENAI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai/"
$env:OPENAI_MODEL = Read-Host "Gemini model ID supporting images and JSON mode"
$env:OPENAI_API_KEY = [System.Net.NetworkCredential]::new("", (Read-Host "Gemini API key" -AsSecureString)).Password
docker compose -f compose.ocr.yaml up -d --build
Invoke-RestMethod http://127.0.0.1:8000/health
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=ocr"
```

If the container is still starting, retry the health check. For OpenAI set
OPENAI_BASE_URL to https://api.openai.com/v1 and use the matching key and model.
The ocr profile binds the full Spring app to loopback. Both services lack
authentication for scanning. Keep them local and avoid exposing them via tunnels.

In Postman send POST http://127.0.0.1:8080/api/v1/receipts/scan with Body →
form-data → file (File). Select a JPEG or PNG up to 5 MiB. Let Postman set the
multipart boundary. Alternatively use a second terminal.

```powershell
curl.exe -F "file=@receipt.jpg" http://127.0.0.1:8080/api/v1/receipts/scan
```

Example response

```json
{"merchant_name":"Market","merchant_address":null,"transaction_date":"2026-12-28","transaction_time":"12:00","total_amount":2.45,"line_items":[{"item_name":"Tea","item_quantity":1,"item_price":2.45}]}
```

Review amounts and quantities manually. Nothing is written to PostgreSQL.
400 indicates missing or empty file, 413 too large, 415 unsupported signature,
502 failed or incomplete OCR, 503 service unreachable, 504 timeout.

Run isolated tests with .\mvnw.cmd "-Dtest=ReceiptControllerTest" test.
After stopping Spring with Ctrl+C, remove the container and clear the key
in the original shell.

```powershell
docker compose -f compose.ocr.yaml down
Remove-Item Env:OPENAI_API_KEY
```
