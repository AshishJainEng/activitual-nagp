# Activityual User Walkthrough

This scenario demonstrates the complete Activityual experience: account creation, habit setup, status tracking, analytics, and personalized recommendations.

## Scenario setup

- User: `maya`
- Email: `maya@example.com`
- Habits:
  - Morning Reading — `LEARNING`, `DAILY`
  - Evening Workout — `FITNESS`, `DAILY`
- Date: December 1, 2026

Set `{{baseUrl}}` to the CloudFront domain or ALB DNS, and set `{{jwtToken}}` after login.

## 1. Register

```http
POST {{baseUrl}}/api/auth/register
Content-Type: application/json

{
  "username": "maya",
  "email": "maya@example.com",
  "password": "StrongPassword123!"
}
```

Sample response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.sample-token",
  "username": "maya",
  "email": "maya@example.com"
}
```

Store the returned token as `{{jwtToken}}`.

## 2. Log in

```http
POST {{baseUrl}}/api/auth/login
Content-Type: application/json

{
  "username": "maya",
  "password": "StrongPassword123!"
}
```

Sample response:

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.sample-token",
  "username": "maya",
  "email": "maya@example.com"
}
```

## 3. Create Morning Reading

```http
POST {{baseUrl}}/api/activities
Authorization: Bearer {{jwtToken}}
Content-Type: application/json

{
  "title": "Morning Reading",
  "frequency": "DAILY",
  "category": "LEARNING",
  "notes": "Read for 20 minutes before breakfast"
}
```

Sample response:

```json
{
  "id": 101,
  "userId": "maya",
  "title": "Morning Reading",
  "frequency": "DAILY",
  "category": "LEARNING",
  "notes": "Read for 20 minutes before breakfast",
  "createdAt": "2026-12-01T07:50:00",
  "updatedAt": "2026-12-01T07:50:00"
}
```

## 4. Create Evening Workout

```http
POST {{baseUrl}}/api/activities
Authorization: Bearer {{jwtToken}}
Content-Type: application/json

{
  "title": "Evening Workout",
  "frequency": "DAILY",
  "category": "FITNESS",
  "notes": "Strength and mobility session"
}
```

Sample response:

```json
{
  "id": 102,
  "userId": "maya",
  "title": "Evening Workout",
  "frequency": "DAILY",
  "category": "FITNESS",
  "notes": "Strength and mobility session",
  "createdAt": "2026-12-01T18:45:00",
  "updatedAt": "2026-12-01T18:45:00"
}
```

## 5. Mark Morning Reading COMPLETED

```http
POST {{baseUrl}}/api/tracking
Authorization: Bearer {{jwtToken}}
Content-Type: application/json

{
  "habitId": 101,
  "habitTitle": "Morning Reading",
  "status": "COMPLETED",
  "notes": "Read two chapters",
  "loggedAt": "2026-12-01T08:15:00"
}
```

Sample response:

```json
{
  "id": 501,
  "userId": "maya",
  "habitId": 101,
  "habitTitle": "Morning Reading",
  "status": "COMPLETED",
  "notes": "Read two chapters",
  "loggedAt": "2026-12-01T08:15:00"
}
```

## 6. Mark Evening Workout MISSED

```http
POST {{baseUrl}}/api/tracking
Authorization: Bearer {{jwtToken}}
Content-Type: application/json

{
  "habitId": 102,
  "habitTitle": "Evening Workout",
  "status": "MISSED",
  "notes": "Skipped because of a late meeting",
  "loggedAt": "2026-12-01T19:10:00"
}
```

Sample response:

```json
{
  "id": 502,
  "userId": "maya",
  "habitId": 102,
  "habitTitle": "Evening Workout",
  "status": "MISSED",
  "notes": "Skipped because of a late meeting",
  "loggedAt": "2026-12-01T19:10:00"
}
```

## 7. View tracking history

```http
GET {{baseUrl}}/api/tracking
Authorization: Bearer {{jwtToken}}
```

The response is a list containing both tracking entries. This data is saved in RDS MySQL and included in the `ActivityCompleted` event payload.

## 8. Trigger analytics processing

Normally, the tracking service publishes this event asynchronously through EventBridge and Lambda. For an immediate verification in Postman:

```http
POST {{baseUrl}}/api/events/activity-completed
Authorization: Bearer {{jwtToken}}
Content-Type: application/json

{
  "source": "com.activityual.tracking",
  "detail-type": "ActivityCompleted",
  "detail": {
    "userId": "maya",
    "habitId": 101,
    "status": "COMPLETED",
    "loggedAt": "2026-12-01T08:15:00",
    "history": [
      {
        "habitTitle": "Morning Reading",
        "status": "COMPLETED",
        "loggedAt": "2026-12-01T08:15:00"
      },
      {
        "habitTitle": "Evening Workout",
        "status": "MISSED",
        "loggedAt": "2026-12-01T19:10:00"
      }
    ]
  }
}
```

## 9. Check Analytics

```http
GET {{baseUrl}}/api/analytics
Authorization: Bearer {{jwtToken}}
```

Example response:

```json
{
  "userId": "maya",
  "currentStreak": 1,
  "longestStreak": 1,
  "consistencyRate": 50.0,
  "totalLogs": 2,
  "completedCount": 1,
  "missedCount": 1,
  "missedRate": 50.0,
  "mostMissedHabit": "Evening Workout",
  "updatedAt": "2026-12-01T19:12:30Z"
}
```

Interpretation:

- **Current streak:** 1 day
- **Longest streak:** 1 day
- **Consistency:** 50% (1 completed out of 2 logs)
- **Missed:** 1 session, or 50% of the current history
- **Most-missed habit:** Evening Workout

## 10. Visit Recommendations

```http
GET {{baseUrl}}/api/recommendations
Authorization: Bearer {{jwtToken}}
```

Example response:

```json
{
  "userId": "maya",
  "recommendedTimeWindow": "08:00 - 09:00",
  "peakHour": 8,
  "timingSuggestion": "You complete most activities between 08:00 - 09:00. Schedule your highest-priority habit in this window.",
  "frequencySuggestion": "Solid progress (50.0% consistency). Anchor 'Evening Workout' immediately after an existing routine.",
  "focusHabit": "Evening Workout",
  "generatedAt": "2026-12-01T19:12:30Z"
}
```

The recommendations page should show:

- **Optimal time window:** 08:00–09:00
- **Peak hour:** 8:00 AM
- **Frequency recommendation:** Anchor Evening Workout after an existing routine to improve the 50% consistency rate.
- **Focus habit:** Evening Workout
