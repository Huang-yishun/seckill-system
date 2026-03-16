# Seckill Project Demonstration Script
# Usage: powershell -ExecutionPolicy Bypass -File .\demo_seckill.ps1

$baseUrl = "http://localhost:8080"
$activityName = "Spring Seckill 2026"
$skuId = 1001
$totalStock = 5

Write-Host "`n[1/5] Creating Activity... (Total Stock: $totalStock)" -ForegroundColor Cyan
$createBody = @{
    name = $activityName
    startTime = [DateTime]::Now.AddMinutes(-5).ToString("yyyy-MM-ddTHH:mm:ss")
    endTime = [DateTime]::Now.AddHours(1).ToString("yyyy-MM-ddTHH:mm:ss")
    skuId = $skuId
    totalStock = $totalStock
    limitPerUser = 1
} | ConvertTo-Json

$activityResponse = Invoke-RestMethod -Uri "$baseUrl/api/admin/activities" -Method Post -Body $createBody -ContentType "application/json"
$activityId = $activityResponse.data.id
Write-Host "Success! Activity ID: $activityId"

Write-Host "`n[2/5] Starting Activity (Status -> RUNNING)..." -ForegroundColor Cyan
Invoke-RestMethod -Uri "$baseUrl/api/admin/activities/$activityId/status/RUNNING" -Method Post

Write-Host "`n[3/5] Simulating Concurrent Requests (5 Users)..." -ForegroundColor Cyan
$requestIds = @()
for ($i = 1; $i -le 5; $i++) {
    $userId = 100 + $i
    $body = @{
        userId = $userId
        activityId = $activityId
        skuId = $skuId
    } | ConvertTo-Json
    $resp = Invoke-RestMethod -Uri "$baseUrl/api/seckill/request" -Method Post -Body $body -ContentType "application/json"
    $requestIds += $resp.data
    Write-Host "User $userId requested, RequestId: $($resp.data)"
}

Write-Host "`n[4/5] Testing Idempotency (User 101 again)..." -ForegroundColor Yellow
try {
    $body = @{ userId = 101; activityId = $activityId; skuId = $skuId } | ConvertTo-Json
    Invoke-RestMethod -Uri "$baseUrl/api/seckill/request" -Method Post -Body $body -ContentType "application/json"
} catch {
    Write-Host "Expected Behavior: User 101 blocked. Error: $($_.Exception.Message)" -ForegroundColor Green
}

Write-Host "`n[5/5] Verifying Order Status (Wait 2s for MQ)..." -ForegroundColor Cyan
Start-Sleep -Seconds 2
foreach ($rid in $requestIds) {
    $orderResp = Invoke-RestMethod -Uri "$baseUrl/api/seckill/orders/$rid" -Method Get
    Write-Host "RequestId: $rid -> Status: $($orderResp.data.status)"
}

Write-Host "`nDemo Finished!" -ForegroundColor Green
Write-Host "Tips:"
Write-Host "1. Check Redis Key 'seckill:stock:${activityId}:${skuId}' should be 0."
Write-Host "2. Check MySQL Table 'seckill_order' should have 5 records."
Write-Host "3. Check MySQL Table 'seckill_stock' (available_stock) should be 0."
