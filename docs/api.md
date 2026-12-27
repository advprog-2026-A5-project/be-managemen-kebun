# API

## Kebun

All endpoints need `Authorization: Bearer <JWT from the auth service>`. `GET` works for every role, the rest only for Admin Utama.

| Method | Path | Description |
|---|---|---|
| `POST` | `/kebun` | Create a kebun |
| `GET` | `/kebun?name=&code=` | Search, both filters are optional |
| `GET` | `/kebun/{code}` | One kebun |
| `GET` | `/kebun/{code}/detail` | One kebun with its `mandorId` and `supirIds` |
| `GET` | `/kebun/{code}/supir?name=` | Supir at this kebun, with their names |
| `PUT` | `/kebun/{code}` | Update, the code in the body must be the same |
| `DELETE` | `/kebun/{code}` | Delete, fails while a mandor is assigned |
| `POST` | `/kebun/{code}/mandor/assign` | Body: `{"mandorId": "7"}` |
| `POST` | `/kebun/{code}/mandor/reassign` | Body: `{"mandorId": "7", "replacementKebunCode": "KB002"}` |
| `POST` | `/kebun/{code}/supir/assign` | Body: `{"supirId": "9"}` |
| `POST` | `/kebun/{code}/supir/reassign` | Body: `{"supirId": "9", "replacementKebunCode": "KB002"}` |

A kebun looks like this. `luas` is in hectares, `x` is latitude and `y` is longitude. The four corners can be in any order.

```json
{
  "name": "Kebun Sawit A",
  "code": "KB001",
  "luas": 100.0,
  "coordinates": [
    { "x": 0, "y": 0 },
    { "x": 0, "y": 2 },
    { "x": 2, "y": 2 },
    { "x": 2, "y": 0 }
  ]
}
```

## Internal

For the other MySawit services. These need the `X-Internal-Api-Token` header instead of a JWT.

| Method | Path |
|---|---|
| `GET` | `/internal/mandors/{mandorId}/kebun` |
| `GET` | `/internal/supirs/{supirId}/kebun` |

```json
{
  "mandorId": 7,
  "kebunId": null,
  "kebunCode": "KB001",
  "kebunName": "Kebun Sawit A",
  "active": true
}
```

Someone without a kebun gets `"active": false`, not a 404. Use `kebunCode` as the key, `kebunId` is always `null` for now.

## Errors

| Status | When |
|---|---|
| `400` | Invalid data, unknown user or wrong role |
| `401` / `403` | Token missing or invalid / role not allowed |
| `404` | Kebun not found |
| `409` | Code already used, overlap, or the kebun still has a mandor |
| `502` | The auth service could not be reached |

```json
{ "status": "409", "error": "Conflict", "message": "Kebun coordinates overlap with kebun KB002" }
```
