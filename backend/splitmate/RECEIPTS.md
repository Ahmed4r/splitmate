# Scan a receipt locally without Docker

Use Python 3.11+ (tested with 3.12), JDK 21 and your usual PostgreSQL database.
In PowerShell from backend/splitmate run

```powershell
py -3 start_ocr.py
```

If you only have the python command, use python start_ocr.py.
The first launch needs internet access. It downloads four verified files from
[receipt-ocr](https://github.com/bhimrazy/receipt-ocr/tree/46cf4eb363fe7ad7cb86da661f1986b215c20779/app)
and installs locked dependencies under %LOCALAPPDATA%/SplitMate.
Enter your [Groq API key](https://console.groq.com/keys) at the hidden prompt,
or set GROQ_API_KEY in this terminal. The default vision model is
qwen/qwen3.8-27b. Override it with GROQ_MODEL. The launcher maps these to
the OpenAI-compatible settings required by receipt-ocr in the child process.
To use another provider explicitly set RECEIPT_PROVIDER=custom along with
OPENAI_BASE_URL, OPENAI_MODEL and OPENAI_API_KEY. Check the printed destination.
The provider receives the image and may bill your account. Test with synthetic data.
Keep this terminal open. Stop with Ctrl+C.

In another terminal in the same folder, stop any old Spring instance and run

```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=ocr"
```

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
