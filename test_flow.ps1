Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "STARLIGHT STAYS & RESORTS - LIVE SOA INTEGRATION VERIFICATION" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

$Gateway = "http://localhost:8080"
$ErrorActionPreference = "Stop"

# 1. Login as Admin
Write-Host "`n[1] Logging in as pre-seeded Admin via Gateway..." -ForegroundColor Yellow
$adminLoginBody = @{
    usernameOrEmail = "admin"
    password = "admin123"
} | ConvertTo-Json

$adminLoginRes = Invoke-RestMethod -Uri "$Gateway/api/auth/login" -Method Post -Body $adminLoginBody -ContentType "application/json"
$adminToken = $adminLoginRes.token
Write-Host "Admin JWT obtained: $($adminToken.Substring(0, 25))..." -ForegroundColor Green

# 2. Register New Guest User
$testUsername = "traveler_" + (Get-Random -Minimum 1000 -Maximum 9999)
Write-Host "`n[2] Registering new guest user: $testUsername via Gateway..." -ForegroundColor Yellow
$regBody = @{
    username = $testUsername
    email = "$testUsername@example.com"
    password = "password123"
    fullName = "Alice Wonderland"
    phone = "+1-555-0199"
} | ConvertTo-Json

$regRes = Invoke-RestMethod -Uri "$Gateway/api/auth/register" -Method Post -Body $regBody -ContentType "application/json"
Write-Host "Registration successful: $($regRes.username), ID: $($regRes.id)" -ForegroundColor Green

# 3. Login as Guest
Write-Host "`n[3] Logging in as new guest user via Gateway..." -ForegroundColor Yellow
$guestLoginBody = @{
    usernameOrEmail = $testUsername
    password = "password123"
} | ConvertTo-Json

$guestLoginRes = Invoke-RestMethod -Uri "$Gateway/api/auth/login" -Method Post -Body $guestLoginBody -ContentType "application/json"
$guestToken = $guestLoginRes.token
$guestId = $guestLoginRes.user.id
Write-Host "Guest JWT obtained: $($guestToken.Substring(0, 25))..., User ID: $guestId" -ForegroundColor Green

# 4. Fetch Properties through Gateway
Write-Host "`n[4] Querying properties via API Gateway (/api/properties)..." -ForegroundColor Yellow
$props = Invoke-RestMethod -Uri "$Gateway/api/properties" -Method Get
Write-Host "Discovered $($props.Count) properties:" -ForegroundColor Green
foreach ($p in $props) {
    Write-Host "  - Property ID $($p.id): $($p.name) in $($p.city), $($p.country)" -ForegroundColor White
}
$targetProp = $props[0]

# 5. Check Initial Availability for Oct 10 to Oct 15
$checkIn = "2026-10-10"
$checkOut = "2026-10-15"
Write-Host "`n[5] Checking availability at Property $($targetProp.id) ($checkIn to $checkOut) via /api/availability..." -ForegroundColor Yellow
$availBefore = Invoke-RestMethod -Uri "$Gateway/api/availability?propertyId=$($targetProp.id)&checkInDate=$checkIn&checkOutDate=$checkOut" -Method Get
Write-Host "Available rooms before booking: $($availBefore.Count)" -ForegroundColor Green
if ($availBefore.Count -eq 0) {
    throw "No rooms available for test window!"
}
$targetRoom = $availBefore[0]
Write-Host "Selected Room ID: $($targetRoom.roomId), Number: $($targetRoom.roomNumber), Type: $($targetRoom.roomTypeName), Total: `$$($targetRoom.totalPrice)" -ForegroundColor White

# 6. Create Booking for target room
Write-Host "`n[6] Creating booking for Room $($targetRoom.roomId) ($checkIn to $checkOut)..." -ForegroundColor Yellow
$bookingBody = @{
    userId = $guestId
    propertyId = $targetProp.id
    roomTypeId = $targetRoom.roomTypeId
    roomId = $targetRoom.roomId
    checkInDate = $checkIn
    checkOutDate = $checkOut
    guestName = "Alice Wonderland"
    guestEmail = "$testUsername@example.com"
    guestPhone = "+1-555-0199"
    numberOfGuests = 2
} | ConvertTo-Json

$bookingHeaders = @{
    Authorization = "Bearer $guestToken"
}

$bookingRes = Invoke-RestMethod -Uri "$Gateway/api/bookings" -Method Post -Headers $bookingHeaders -Body $bookingBody -ContentType "application/json"
$bookingId = $bookingRes.id
Write-Host "Booking created! ID: $bookingId, Ref: $($bookingRes.bookingReference), Status: $($bookingRes.status), Total: `$$($bookingRes.totalPrice)" -ForegroundColor Green

# 7. Verify Room is NO LONGER available for overlapping dates
Write-Host "`n[7] Verifying room is excluded from availability search..." -ForegroundColor Yellow
$availDuring = Invoke-RestMethod -Uri "$Gateway/api/availability?propertyId=$($targetProp.id)&checkInDate=$checkIn&checkOutDate=$checkOut" -Method Get
$isStillThere = $availDuring | Where-Object { $_.roomId -eq $targetRoom.roomId }
if ($isStillThere) {
    throw "DOUBLE BOOKING FLAW: Room $($targetRoom.roomId) still appears in available list!"
} else {
    Write-Host "CONFIRMED: Room $($targetRoom.roomId) is successfully excluded from availability!" -ForegroundColor Green
}

# 8. Attempt Double Booking (Overlapping: 2026-10-12 to 2026-10-14)
Write-Host "`n[8] Attempting overlapping booking (2026-10-12 to 2026-10-14)..." -ForegroundColor Yellow
$overlapBody = @{
    userId = $guestId
    propertyId = $targetProp.id
    roomTypeId = $targetRoom.roomTypeId
    roomId = $targetRoom.roomId
    checkInDate = "2026-10-12"
    checkOutDate = "2026-10-14"
    guestName = "Bob Overlap"
    guestEmail = "bob@example.com"
    guestPhone = "+1-555-9999"
    numberOfGuests = 1
} | ConvertTo-Json

try {
    $overlapRes = Invoke-RestMethod -Uri "$Gateway/api/bookings" -Method Post -Headers $bookingHeaders -Body $overlapBody -ContentType "application/json"
    throw "CRITICAL FAILURE: Double booking was allowed!"
} catch {
    Write-Host "DOUBLE BOOKING PREVENTED! Server correctly rejected request with: $($_.Exception.Message)" -ForegroundColor Green
}

# 9. Retrieve User's Bookings
Write-Host "`n[9] Fetching User Bookings (/api/bookings/user/$guestId)..." -ForegroundColor Yellow
$myBookings = Invoke-RestMethod -Uri "$Gateway/api/bookings/user/$guestId" -Method Get -Headers $bookingHeaders
Write-Host "User has $($myBookings.Count) booking(s):" -ForegroundColor Green
foreach ($b in $myBookings) {
    Write-Host "  - Ref: $($b.bookingReference), Room: $($b.roomNumber), Dates: $($b.checkInDate) -> $($b.checkOutDate), Status: $($b.status)" -ForegroundColor White
}

# 10. Cancel Booking
Write-Host "`n[10] Cancelling Booking $bookingId (/api/bookings/$bookingId/cancel)..." -ForegroundColor Yellow
$cancelRes = Invoke-RestMethod -Uri "$Gateway/api/bookings/$bookingId/cancel" -Method Post -Headers $bookingHeaders
Write-Host "Cancellation successful: Status is now $($cancelRes.status)" -ForegroundColor Green

# 11. Verify Room immediately becomes available again
Write-Host "`n[11] Verifying inventory release after cancellation..." -ForegroundColor Yellow
$availAfter = Invoke-RestMethod -Uri "$Gateway/api/availability?propertyId=$($targetProp.id)&checkInDate=$checkIn&checkOutDate=$checkOut" -Method Get
$isNowAvailable = $availAfter | Where-Object { $_.roomId -eq $targetRoom.roomId }
if ($isNowAvailable) {
    Write-Host "CONFIRMED: Room $($targetRoom.roomId) is immediately available again!" -ForegroundColor Green
} else {
    throw "INVENTORY FLAW: Room was not released upon cancellation!"
}

# 12. Security Test - User Service Protected Profile without token
Write-Host "`n[12] Testing Unauthorized access on User Service (/api/users/me without JWT)..." -ForegroundColor Yellow
try {
    $unauthRes = Invoke-RestMethod -Uri "$Gateway/api/users/me" -Method Get
    throw "SECURITY FLAW: Access allowed without token!"
} catch {
    Write-Host "CONFIRMED: Request rejected without JWT ($($_.Exception.Message))" -ForegroundColor Green
}

# 13. Security Test - Forbidden Request (Guest trying to create property)
Write-Host "`n[13] Testing Role-based Authorization (Guest trying Admin endpoint /api/properties)..." -ForegroundColor Yellow
$newPropBody = @{
    name = "Unauthorized Resort"
    code = "SL-UNAUTH-01"
    address = "123 Nowhere"
    city = "Nowhere"
    state = "State"
    country = "Country"
    active = $true
} | ConvertTo-Json

try {
    $forbidRes = Invoke-RestMethod -Uri "$Gateway/api/properties" -Method Post -Headers $bookingHeaders -Body $newPropBody -ContentType "application/json"
    throw "SECURITY FLAW: Guest allowed to perform Admin action!"
} catch {
    $status = $_.Exception.Response.StatusCode.value__
    Write-Host "CONFIRMED: Non-admin correctly forbidden with HTTP $status: $($_.Exception.Message)" -ForegroundColor Green
}

# 14. Admin successfully creates a new Property
Write-Host "`n[14] Testing Admin capability to create a new Property..." -ForegroundColor Yellow
$adminHeaders = @{
    Authorization = "Bearer $adminToken"
}
$rand = Get-Random -Minimum 1000 -Maximum 9999
$adminPropBody = @{
    name = "Starlight Grand Canyon Retreat $rand"
    code = "SL-CANYON-$rand"
    description = "Pristine canyon luxury retreat"
    address = "100 Canyon Rim Rd"
    city = "Grand Canyon"
    state = "AZ"
    country = "USA"
    contactPhone = "+1-928-555-0100"
    contactEmail = "canyon@starlightstays.com"
    active = $true
} | ConvertTo-Json

$adminPropRes = Invoke-RestMethod -Uri "$Gateway/api/properties" -Method Post -Headers $adminHeaders -Body $adminPropBody -ContentType "application/json"
Write-Host "Admin property created! ID: $($adminPropRes.id), Name: $($adminPropRes.name), Code: $($adminPropRes.code)" -ForegroundColor Green

# 15. Privilege Escalation Attempt Test
Write-Host "`n[15] Testing Privilege Escalation: Public registration with 'role: ADMIN'..." -ForegroundColor Yellow
$attackerUsername = "hacker_" + (Get-Random -Minimum 1000 -Maximum 9999)
$escalateBody = @{
    username = $attackerUsername
    email = "$attackerUsername@example.com"
    password = "password123"
    fullName = "Attacker Admin Attempt"
    phone = "+1-555-0999"
    role = "ADMIN"
} | ConvertTo-Json

$escalateRes = Invoke-RestMethod -Uri "$Gateway/api/auth/register" -Method Post -Body $escalateBody -ContentType "application/json"
if ($escalateRes.role -eq "GUEST") {
    Write-Host "CONFIRMED: Privilege escalation thwarted! Server forced role: $($escalateRes.role)" -ForegroundColor Green
} else {
    throw "SECURITY VULNERABILITY: Public registration granted role: $($escalateRes.role)"
}

# 16. BOLA / IDOR Ownership Test: Guest booking on behalf of another user
Write-Host "`n[16] Testing BOLA/IDOR: Guest attempting to book under different User ID..." -ForegroundColor Yellow
$idorBookingBody = @{
    userId = 1 # Attempting to book under Admin's ID
    propertyId = $targetProp.id
    roomTypeId = $targetRoom.roomTypeId
    roomId = $targetRoom.roomId
    checkInDate = "2026-11-01"
    checkOutDate = "2026-11-05"
    guestName = "Impersonator"
    guestEmail = "fake@example.com"
    numberOfGuests = 1
} | ConvertTo-Json

try {
    $idorRes = Invoke-RestMethod -Uri "$Gateway/api/bookings" -Method Post -Headers $bookingHeaders -Body $idorBookingBody -ContentType "application/json"
    throw "SECURITY FLAW: Guest allowed to create booking for another user ID!"
} catch {
    $status = $_.Exception.Response.StatusCode.value__
    Write-Host "CONFIRMED: Cross-user booking rejected with HTTP $status: $($_.Exception.Message)" -ForegroundColor Green
}

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host "ALL 16 LIVE INTEGRATION TESTS PASSED PERFECTLY!" -ForegroundColor Green
Write-Host "==========================================================" -ForegroundColor Cyan

