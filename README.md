# LeadMap — แอปค้นหาธุรกิจและจัดการ Lead สำหรับทีมเซลล์

แอปพลิเคชัน Android ด้วย **Kotlin 100%**, **Jetpack Compose**, **Material Design 3**, **Clean Architecture + MVVM**, **Hilt DI**, **Room Database**, **DataStore Preferences** และ **Modular Map Provider Pattern**

## โครงสร้างสถาปัตยกรรม

```text
app/src/main/java/com/leadmap/app/
├── domain/
│   ├── model/         # NormalizedPlace, ProviderType, SavedLead, LeadStatus, SearchFilters
│   ├── provider/      # Unified Interface: MapProvider
│   ├── repository/    # Repository interfaces
│   └── util/          # GeoMath (Haversine distance & Thai formatting)
├── data/
│   ├── local/         # Room Entities, DAOs, Database, ProviderPreferencesDataStore
│   ├── providers/     # OsmMapProvider, GoogleMapsProvider, MapboxMapProvider, LongdoMapProvider
│   ├── export/        # LeadCsvExporter (UTF-8 BOM CSV สำหรับ Excel ภาษาไทย)
│   └── repository/    # Implementations + offline cache & demo fallback
├── di/                # Hilt modules (OkHttp, Room, Repository bindings)
├── navigation/        # Navigation Compose shell (BottomBar / NavigationRail + transitions)
├── presentation/
│   ├── discover/      # Map Discovery Screen (Floating search, filters, clustering, sheets)
│   ├── detail/        # Place Detail Screen (Hero header, contact actions, status, notes)
│   ├── leads/         # Saved Leads Screen (KPI, SwipeToDismiss, menu, Export CSV)
│   └── settings/      # Provider Settings Screen (Switch provider, API keys, connection test)
└── ui/
    ├── theme/         # Material 3 Theme (Dynamic Color, Dark/Light, Typography, 4dp/8dp shapes)
    ├── components/    # InteractiveMapCanvas, ShimmerLoading, StatusComponents, EmptyStateView
    └── util/          # IntentActions (โทร, เปิดเว็บ, นำทาง)
```

## Unified Interface (`MapProvider`)

ทุกผู้ให้บริการถูกแยกออกจาก UI และ Business Logic ผ่าน `MapProvider`:
- `searchPlaces(filters, apiKey)`
- `getPlaceDetails(placeId, apiKey)`
- `geocode(address, apiKey)`
- `getDirections(origin, destination, apiKey)`
- `testConnection(apiKey)`

รองรับ 4 ผู้ให้บริการในตัว:
1. **OpenStreetMap / Nominatim + OSRM** — ใช้งานได้ทันทีโดยไม่ต้องใช้ API Key
2. **Google Maps / Places API (New v1)** — กรอก API Key ในหน้าผู้ให้บริการ
3. **Mapbox Geocoding v6 + Directions v5** — กรอก Access Token (`pk.*`) ในหน้าผู้ให้บริการ
4. **Longdo Map (ประเทศไทย)** — กรอก Key จาก `map.longdo.com`

> เมื่อยังไม่กรอก API Key หรือออฟไลน์ แอปจะใช้แคชจาก Room และข้อมูลตัวอย่างธุรกิจในกรุงเทพฯ อัตโนมัติ (เปิด/ปิดได้ในหน้าตั้งค่า)

## การ Build และรันทดสอบ

```bash
gradle testDebugUnitTest assembleDebug
```
หรือเปิดโฟลเดอร์ `LeadMap/` ด้วย **Android Studio** และกด Run บน Emulator/อุปกรณ์ Android (API 26+)
