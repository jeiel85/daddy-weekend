# 주말 코스

![주말 코스](docs/assets/feature-graphic.png)

아이와 갈 곳을 고르고 하루 시간표를 짜는 안드로이드 앱입니다. 기록과 사진은 휴대폰 안에만 두고, 앱에는 인터넷 권한이 없습니다.

## 기능

- **갈 곳**: 네이버 지도나 카카오맵에서 공유하면 이름, 주소, 링크를 읽어 담습니다. 가는 시간, 머무는 시간, 비용, 나이, 쉬는 요일, 여닫는 시각을 적어 둘 수 있습니다
- **할 거리**: 집에서 할 것과 나가서 할 것 60가지가 하는 법과 챙길 것까지 들어 있습니다
- **고르기**: 날, 날씨, 쓸 수 있는 시간, 아빠 체력을 고르면 아이 나이에 맞는 것을 줄 세웁니다. 최근에 다녀온 곳과 별로였던 곳은 뒤로 갑니다
- **코스**: 들를 곳을 이으면 도착 시각과 집에 오는 시각을 셉니다. 쉬는 요일, 여닫는 시각, 예약, 점심, 늦은 귀가를 미리 알립니다. 시간표를 글로 보낼 수 있습니다
- **나간 날**: 출발과 한 곳이 끝난 때를 누르면 남은 시간표를 지금부터 다시 셉니다
- **챙길 것**: 아이 나이와 가는 곳에 맞춰 적어 주고, 전날 저녁과 출발 한 시간 전에 알립니다
- **다녀온 날**: 곳마다 어땠는지와 쓴 돈, 메모, 사진 한 장을 남깁니다. 한 해의 주말이 노선의 역으로 그려지고 다녀온 주말이 채워집니다
- 사진까지 담는 백업 파일, 가장 가까운 코스를 보이는 위젯

## 구조

MVVM 한 모듈입니다. 화면은 `Weekend`를 받아 그리고, 바꾸는 일은 `WeekendActions`로만 부탁합니다.

| 패키지 | 맡은 일 |
| --- | --- |
| `domain` | 화면과 저장소를 모르는 규칙. 시간표(`Course`), 미리 알리기(`Checks`), 고르기(`Picks`), 처음 채우는 값(`Drafts`), 챙길 것(`Packs`), 할 거리(`Ideas`), 공유받은 글 읽기(`PlaceText`), 백업 형식(`BackupJson`), 1.0 코스 바꾸기(`OldWeekend`) |
| `data` | Room 표와 마이그레이션, `WeekendRepository`, 사진 파일, 백업 zip, 설정 |
| `notification` | 알람 예약과 알림 |
| `widget` | 홈 화면 위젯 |
| `viewmodel` | 화면용 상태와 화면이 부탁하는 일 |
| `ui` | `theme`(색·글꼴), `components`(노선 그림 `Route` 포함), `screens` |

지킬 것

- 인터넷과 위치 권한을 넣지 않습니다. 가는 시간은 사용자가 적은 값만 씁니다.
- 들를 곳(`Stop`)은 고른 장소를 가리키되 이름과 시간을 따로 간직합니다. 장소를 고치거나 지워도 지난 기록이 바뀌지 않아야 합니다.
- `Ideas`의 `key`는 기록에 남습니다. 바꾸거나 다른 할 거리에 다시 쓰지 않습니다. 할 거리를 빼거나 조건을 바꾸면 어떤 나이와 조건에서도 고를 것이 셋은 남는지 `CourseTest`가 봅니다.
- 사진 파일과 기록을 함께 바꾸는 일은 `WeekendApp.photoLock` 안에서 합니다.
- 데이터베이스를 바꾸면 버전을 올리고 마이그레이션과 `MigrationTest`를 함께 고칩니다. `fallbackToDestructiveMigration`은 쓰지 않습니다.
- 주홍은 코스를 그리는 노선에만 씁니다.

## 빌드와 확인

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

JDK 21이 필요합니다. 시험은 모든 화면을 `app/build/screens/`에 그림으로 남기며, CI에서는 `screens` 산출물로 받습니다. 디버그판은 패키지 이름이 달라(`.debug`) 릴리스판과 나란히 설치됩니다.

- Application ID: `com.jeiel85.daddyweekend`
- 버전: 2.0.0 (`versionCode` 3), minSdk 24, targetSdk 36
- 릴리스 서명 파일은 `.keystore/`에만 두고 Git에 넣지 않습니다. 서명 값은 `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` 환경 변수나 `.keystore/release-signing.properties`(`keystorePath`, `storePassword`, `keyPassword`)에서 읽습니다.
- `./gradlew :app:exportReleaseToDesktop`은 Play용 AAB와 릴리스 노트를 바탕화면 Build 폴더로 내보냅니다.

## 글꼴과 그림

- Pretendard: SIL Open Font License 1.1. 필요한 글자만 추려 이름을 바꿔 넣었고, 전문은 `app/src/main/assets/licenses/`에 있습니다.
- 아이콘 원본: `art/icon-1024.png`

## 라이선스

모든 권리를 보유합니다. 저장소는 공개돼 있지만 오픈소스가 아닙니다. 자세한 조건은 [LICENSE](LICENSE)에 있습니다.
