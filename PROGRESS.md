# V0.1 개발 진행 기록

사용자가 직선형 V2를 현 단계의 최종 모델로 확정했다. [최종 모델](models/brownie/blocky_v2/) · [초상화 원본](models/brownie/blocky_v2/previews/hud_v2.png) · [현재 픽셀 HUD](docs/R03/hud.png)

| 단계 | 상태 | 비고 |
|---|---|---|
| R00 | 완료 | 2026-12-12 사용자 완료 확인. 개별 인게임 검사에 대한 당시 기록은 아래 참조 |
| R01-A/B | 완료 | 2026-12-12 사용자 확정. 직선형 V2를 기본 모델로 채택 |
| R01-C1 | 완료 | 2026-12-26 사용자 확정. 대기·걷기·달리기, 뒤로 걷기와 [동작 전환](docs/R01/transitions.png). 웅크리기는 아래 한쪽 무릎 자세로 확정 |
| R01 소총 휴대 이동 | 완료 | 2026-12-26 사용자 확정. 양손 휴대 동작 4개, 시선을 따라가는 머리 |
| 추가 요청 · 사격 모션 | 완료 | 2026-12-26 사용자 확정. 서기·달리기·엎드리기, [위아래 조준과 걸으며 쏘기](docs/R01/fixes_before_after.png) |
| R01-C2 채굴·웅크리기 | 완료 | 2026-12-13 사용자 인게임 확정. [채굴](docs/BoundV2/tool3.png) · [한쪽 무릎 자세](docs/BoundV2/kneel.png) |
| R01-C2 기타 도구 사용 | 완료 | 2026-12-26 사용자 확정. 삽·괭이·도끼·블록 놓기·칼·활·방패 |
| R01 기본 모션 | 완료 | 2026-12-16 사용자 확정. 웅크린 이동, 낮은 포복, 점프·낙하·착지, 음식·음료 섭취, 피격·사망. [동작별 미리보기](docs/BasicMotion/index.html) |
| R01-D 중 요청 부분 | 완료 | 2026-12-26 사용자 확정. 일반 아이템 유지, 귀속 장비 전환과 테스트 카드 호환 |
| R02 | 완료 | 2026-12-13 사용자 인게임 확정. [픽셀 HUD](docs/R03/hud.png) · 좌하단 상태, 우하단 3칸 묶음과 경험치 배치 유지 |
| R03-A | 완료 | 사용자가 [두 화면 전환 시안](docs/R03-A/Brownie_R03-A.html)을 적용하도록 지시. 시안 선택에 한함 |
| R03 게임 연동 | 완료 | 2026-12-13 사용자 인게임 확정. [장비](docs/R03/gear.png) · [소지품](docs/R03/items.png) · 기존 슬롯과 두 화면 전환 유지 |
| R04 | 완료 | 2026-12-26 사용자 확정. 귀속 소총, 사격, 탄약 소비와 재장전. [재장전](docs/R04/reload_third_person.png) · 내구도는 R05, 정비는 R10 범위 |
| R05-A 탄약 HUD 시안 | 완료 | 2026-12-26 사용자가 이 시안으로 구현을 지시. 숫자 중심 배치에 총알 눈금을 합치도록 결정. [시안](docs/R05-A/ammo_hud.png) · [상태별](docs/R05-A/ammo_hud_states.png) |
| R05 | 완료 | 2026-12-26 사용자가 현재 상태로 진행하기로 결정. [탄약 HUD](docs/R05/hud.png) · [상태별](docs/R05/states.png) · [탄약 제작](docs/R05/craft.png) · 소총 내구도. 수리는 R10 범위 |
| R06-A 길리슈트 시안 | 완료 | 2026-12-26 사용자가 머리와 상반신을 덮는 도롱이 형태, 두 부위로 결정. [시안](docs/R06-A/dorongi.png) |
| R06 | 완료 | 2026-12-26 사용자 확정. 길리 후드와 도롱이. [착용](docs/R06/worn.png) · [장비 화면](docs/R06/gear.png) · [제작](docs/R06/craft.png) |
| R07-A 침낭 시안 | 완료 | 2026-12-26 사용자가 군 복무 때 쓰던 침낭을 기준으로 정하고, 두건 밖으로 얼굴만 내놓는 1안으로 구현을 지시. [시안](docs/R07-A/sleeping_bag.png) |
| R07 | 사용자 검증 대기 | 군용 침낭, 부활 지점, 자는 모습. [게임 화면](docs/R07/sleep.png) · [제작](docs/R07/craft.png) |
| R08 | 미착수 | 빈 텐트 |
| R09-A~F | 미착수 | 시설/저장/안정성 |
| R10 | 미착수 | 작업대 |
| R11 | 미착수 | 통합 및 배포 파일 |

## 개발 및 동기화 기준 · 2026-12-17

[비공개 GitHub 저장소](https://github.com/9019paul/Minecraft-LastOrigin-Brownie)의 `master`를 개발 기준으로 사용한다. 첫 기준점은 [cc4a341](https://github.com/9019paul/Minecraft-LastOrigin-Brownie/commit/cc4a34170a2c4e8ac375b85472ea2a655deef0b5)이며 검토한 362개 파일을 포함한다.

1. 작업 전 `git status -sb`와 `git fetch origin`으로 로컬 변경과 원격 이력을 확인한다. 로컬 변경이 없고 원격만 앞서면 `git pull --ff-only origin master`로 동기화한다. 이력이 갈리거나 사용자 변경이 있으면 해당 작업을 보존한다.
2. 요청받은 범위만 작업하고 날짜, 구현 내용, 실제 검증 결과, 미확인 항목을 이 파일에 함께 기록한다. 구현 완료와 사용자 확정을 구분한다.
3. 관련 파일과 `PROGRESS.md`만 선별해 변경 내역을 검토한다. 참고 원본, 외부 JAR, 비밀 정보, 백업, 캐시, 월드와 실행 로그를 제외한다.
4. 작업 단위로 커밋하고 비공개 설정과 원격 주소를 확인한 뒤 `origin/master`에 푸시한다. 로컬과 원격의 커밋 ID가 같은지 확인한다. 동기화가 실패하면 강제로 덮어쓰지 않고 남은 작업을 알린다.

### 저장소 전환과 로컬 정리 · 2026-12-17

- 첫 업로드 후 GitHub와 로컬의 파일 362개 및 커밋 일치를 확인했다. 앞으로 개발 변경과 진행 기록을 같은 작업 단위로 올린다. 아래의 첫 게시 전 기록은 당시 상태를 설명한다.
- 사용자 지정 범위에서 프로젝트와 검증용 복사본의 Gradle `clean`을 실행해 빌드 결과물 153.26 MiB를 삭제했다. 프로젝트 캐시, 남은 검증용 사본, UI 검사 임시 프로필 7개는 휴지통으로 옮겼다. 이 302.07 MiB는 휴지통에서 제거해야 공간이 반환된다.
- 기존 .git 이력과 Gradle Wrapper, 소스·모델·텍스처·동작 파일 및 GitHub에 없는 월드·백업·참고 자료를 유지했다. 게임 기능 변경이나 인게임 테스트는 없었다. 다음 빌드 시 프로젝트 캐시와 결과물이 다시 생성된다.

## 현재 구현과 남은 작업 · 2026-12-17

R00은 완료했고 R01은 대부분 구현했다. R02와 R03은 사용자가 게임에서 확인하고 확정했다. R04는 일부 기능이 동작한다(이후 진행은 아래 2026-12-26 기록 참조). 빌드 버전 문자열 `0.1.0-r00`은 그대로 유지했다. 아래의 과거 기록은 각 작업일 당시의 상태다.

### 구현 근거

| 구분 | 코드와 자산에서 확인한 내용 | 확인이 남은 범위 |
|---|---|---|
| R00 | Java 21, Minecraft 1.21.1, NeoForge 21.1.265, Gradle 9.2.1. `T2Brownie`에서 모드와 테스트 카드 등록 | 다른 PC의 빈 캐시에서 최초 다운로드는 이번에 시험하지 않음 |
| R01 외형·이동 | `BrownieClient`와 `BrownieModel`에서 1인칭 빈손·장비 및 3인칭 V2 모델 렌더링. 일반 아이템은 기본 1인칭 표시 유지. 게임 리소스의 애니메이션 JSON 3개에 15개 클립이 있으며 전환 동작도 포함 | 비무장 기본 이동, 무장 이동·사격과 채굴 외 도구 동작의 최종 사용자 확인 |
| R01 확정 동작 | 직선형 모델, 채굴, 정지 시 한쪽 무릎 자세. `BrownieMotion`에 웅크린 이동, 낮은 포복, 점프·낙하·착지, 음식 섭취, 음료 섭취, 피격, 사망을 연결 | Z는 3인칭 표현만 변경. 경사면·자동 포복·수영 전환·왼손 설정 및 멀티플레이는 기본 모션 확정과 별도 |
| R02·R03 | `BrownieHud`, `PixelUi`, `BrownieInventoryScreen`으로 픽셀 HUD와 실제 인벤토리 슬롯 연결. 장비 화면은 V2 비무장 대기 동작 사용 | 전용 무기·탄약 HUD는 R05 범위 |
| R04 | `BoundEquipment`에서 소총 귀속·보존과 선택 처리. `BrownieShot`에서 서버가 발사 간격과 대상 판정, 피해 및 효과 처리 | 귀속 장비와 사격의 최종 사용자 확인. 탄약 소비, 재장전, 내구도, 정비는 미구현 |
| R05~R11 | 기획과 작업 지침 보유 | 무기 HUD, 길리슈트, 침낭, 텐트 설치·회수·저장·부활 연동, 야전 작업대, 통합 시험 및 배포 미착수 |

이전 게임 검사 기록은 [기본 모션 11개](docs/BasicMotion/checks.txt), [장비·도구 21개](docs/BoundV2/checks.txt), [HUD·인벤토리 22개](docs/R03/checks.txt)에서 확인할 수 있다. 검사 통과와 사용자 확정은 위 단계표에 구분했다.

### GitHub 비공개 등록 준비 · 2026-12-17

- 점검 당시 `master`의 첫 커밋 전이었다. 추적 파일, 스테이징, 커밋, 태그, 스태시, 원격 저장소가 없었다. 기존 Git 객체를 정리하거나 이력을 변경하지 않았다.
- `.gitignore`에서 게임 소스·자산, 편집용 모델, 프로젝트 문서, Gradle 설정과 Wrapper를 선별했다. 참고 원본과 분석 자료, 백업 ZIP, 개인 설정, 캐시 및 월드는 로컬에 유지한다. 과거 기록에서 로컬 전용으로 표시한 파일은 복제본에 없다.
- [README](README.md)에 다른 PC에서의 복구 방법과 조작법을 정리했다. 기존 소스와 모델을 변경하지 않았다. 첫 커밋과 비공개 게시는 사용자가 파일을 검토한 뒤 진행한다.
- 커밋 후보만 복사한 Windows 임시 폴더에서 `.\gradlew.bat --offline --console=plain build` 성공. 이 PC의 Gradle 캐시를 사용했다. `test`는 `NO-SOURCE`이며 `runClient`는 `--dry-run`으로 작업 연결만 확인했다. 이번에는 게임을 실행하지 않았다.
- 복사본에서 `bound_v2/build.py --check`, `bound_v2/check.py` 통과. 별도 모델 복사본에서 `blocky_v2/shape.py`로 제외된 리소스 팩 ZIP을 재생성한 뒤 `blocky_v2/check.py`도 통과했다.

## R04 탄약 소비와 재장전 · 2026-12-26

**사용자 검증 대기.** 사용자가 제안된 잠정 수치로 R04를 진행하도록 지시했다. R01의 이동·무장 동작과 일부 도구의 최종 확인은 남아 있다. [3인칭 재장전](docs/R04/reload_third_person.png) · [1인칭](docs/R04/reload_first_person.png) · [빈 탄창 안내](docs/R04/empty.png)

### 방식과 잠정 수치

- 기존 총기 모드 연동 대신 이미 있던 자체 구현을 이어서 사용했다. 필요한 기능이 단일 소총의 사격과 재장전이고, 귀속 방식과 전용 모델에 맞춰야 하며, 필수 의존성을 늘리지 않기 위해서다. 버전, 로더, 의존성, 모드 ID는 그대로다.
- 장탄 30발, 재장전 40틱(2초), 피해 3, 사거리 32블록, 간격 8틱(달리기 5틱). 탄약 아이템 1개가 1발이다. 장탄·재장전 시간은 `RifleAmmo.java`, 나머지는 `BrownieShot.java`에 있고 `SPEC_V0.1.md`에도 적었다.
- 장탄 수는 귀속 소총 아이템에 저장한다. 처음 쓰는 소총과 이전 월드의 소총은 30발로 시작한다. 재장전이 끝나는 틱에 예비 탄약을 빼고 장탄을 채운다. 도중에 취소되면 아무것도 소비하지 않는다. 사망·재접속 뒤 장탄 수는 유지되고 진행 중인 재장전은 사라진다.
- 크리에이티브는 바닐라 활처럼 탄약을 소비하지 않는다. 상시 탄약 HUD는 R05 범위라서 꺼낼 때, 비었을 때, 재장전할 때만 짧은 문구를 표시한다.

### 변경 파일

- `RifleAmmo.java`(신규): 장탄·예비 탄약 계산, 재장전 시작·취소·완료. 서버에서만 값을 바꾸고 NeoForge의 데이터 동기화로 본인 클라이언트에 사본을 보낸다.
- `BrownieShot.java`, `BoundEquipment.java`, `T2Brownie.java`: 탄약 소비, 소총 데이터 동기화, 탄약 아이템 등록. 차원 이동 시 클라이언트만 소총을 넣은 상태가 되던 불일치를 양쪽 모두 넣도록 맞췄다.
- `client/BrownieClient.java`, `client/BrownieModel.java`, 한영 번역: R 키, 1·3인칭 재장전 동작, 안내 문구.
- `src/main/resources/data/`: 소총 피해 유형. `brownie_reload.animation.json`: 서기·걷기·달리기·무릎 자세에 겹쳐 쓰는 재장전 동작과 엎드리기용 동작. `models/brownie/bound_v2/build.py`가 생성하며 같은 폴더의 장비 편집본에도 재장전 클립을 추가했다. 기존 형상, 텍스처, 클립은 같다.
- `src/gametest/`, `build.gradle`: 게임 내 자동 검사와 `runGameTestServer` 실행 설정. 모드 JAR에는 포함되지 않는다. `.gitignore`에 검사용 구조물(nbt)과 `docs/R04/`를 허용했다.

### 함께 고친 기존 문제

- 연속 사격 시 두 발 중 한 발의 피해가 0이었다. 바닐라가 피격 후 10틱 동안 같은 피해를 무시하기 때문이다. 전용 피해 유형으로 모든 탄이 적용되게 하고 피해를 5에서 3으로 낮췄다.
- 클라이언트와 서버의 틱이 1틱 어긋나면 서버가 발사를 버렸다. 2틱까지 허용하되 평균 간격은 유지한다. 30발 연사가 240틱에서 232틱(이론값)으로 줄었다.
- 엔더 드래곤에게 피해를 주지 못했다. 몸 부위에 맞은 경우 본체를 기준으로 판정한다.

### 검증

- 이번 작업은 Linux 클라우드 환경(OpenJDK 21.0.13.1)에서 했다. `sh gradlew build` 성공. Gradle `test`는 NO-SOURCE다. `sh gradlew runGameTestServer`에서 14개 통과. 연사 피해와 드래곤 검사는 수정 전 방식으로 되돌리면 실패하는 것도 확인했다.
- 프로젝트 사본에 임시 검사 코드를 넣고 가상 화면에서 실제 클라이언트를 실행했다. 새 평지 월드에서 [검사 항목](docs/R04/checks.txt)을 통과하고 캡처를 검토했다. 첫 회귀 검사의 Q·F 보호와 채굴 실패는 검사 코드가 키보드 이벤트를 거치지 않아 곡괭이를 버린 탓이며, 실제 키 입력 경로로 바꾼 뒤 통과했다.
- `bound_v2/check.py` 통과. `bound_v2/build.py --check`는 이 Linux 환경에서 기존 `brownie_kneel.animation.json`의 소수점 끝자리(최대 2e-14) 차이로 실패한다. 이번 변경 전에도 같았고 기존 파일은 바꾸지 않았다. Windows에서 재확인이 필요하다.
- **사용자 확인 필요.** 소리(검사 환경에 음향 장치가 없음), 실제 조작감과 난이도, 1인칭 재장전 모양, Blockbench에서 편집본 열기, 왼손 설정, 멀티플레이.

### 자산과 남은 일

- 탄약 아이콘은 직접 만든 임시 그림이다. `textures/item/placeholder/rifle_ammo.png`(16×16)를 같은 이름으로 교체하거나 `models/item/rifle_ammo.json`의 경로를 바꾸면 된다. 소총 모델에 분리되는 탄창이 없어 재장전 중 탄창은 보이지 않는다.
- 탄약 제작법, 탄약 HUD, 내구도는 R05, 정비는 R10이다. 다음 단계는 시작하지 않았다. 사용자 지시에 따라 `master`에 커밋한다.

## R04 사용자 확정 · 2026-12-26

- **완료.** 사용자가 현재 소총의 보유·사격·탄약 소비·재장전을 그대로 확정했다. 장탄 30발, 재장전 2초, 한 발 피해 3, 사거리 32블록, 발사 간격 8틱(달리기 5틱)을 이후 작업의 기준으로 삼는다.
- 이번에는 문서와 코드 주석만 변경했다. 게임 동작은 커밋 28c33b7과 같다.
- 왼손 설정, 멀티플레이, Blockbench에서 편집본 열기는 이번 확정과 별도로 미확인이다. R01의 기본 이동·무장 동작과 채굴 외 도구 사용도 위 단계표의 사용자 검증 대기를 유지한다. 탄약 아이콘은 임시 자산이다.
- R05는 시작하지 않았다.

## R01 남은 동작 점검과 수정 · 2026-12-26

**사용자 검증 대기.** 사용자가 R05보다 R01 확인을 먼저 하도록 지시했다. 확정되지 않은 동작을 실제 게임에서 옆모습으로 촬영해 점검하고, 보고한 네 가지를 수정했다. [수정 전후](docs/R01/fixes_before_after.png) · [전환 과정](docs/R01/transitions.png)

### 점검에서 정상으로 확인한 것

- 빈손과 소총을 든 상태의 걷기·달리기, 서서 쏘기, 달리며 쏘기.
- 삽으로 길 만들기, 괭이로 밭 갈기, 도끼로 껍질 벗기기, 블록 놓기, 칼 공격은 동작과 게임 결과를 함께 확인했다. 활과 방패는 자세를 확인했다. 왼손 설정에서는 도구가 왼손으로 바뀌고 소총은 오른손에 남는다.

### 수정한 것

- 엎드려 쏘기: 기본 모션의 포복 자세가 상체를 76도까지 숙이면서 총이 15도 아래로 기울고 총구와 왼손이 땅에 묻혔다. 소총을 들었을 때는 상체를 원래 제작한 사격 자세와 비슷한 60도로 두고 총을 수평에 맞췄다. 엎드리는 도중에도 총이 수평을 유지한다. 빈손 포복은 그대로다.
- 위아래 조준: 쏘는 동안 상체와 양팔·총이 시선의 위아래 각도를 따라간다(최대 65도, 엎드렸을 때는 위 35도·아래 3도). 양팔과 총을 한 덩어리로 돌려 손이 총에서 떨어지지 않는다. 총을 들고만 있을 때는 머리만 시선을 따라간다.
- 뒤로 걷기: 앞으로 걷는 동작이 그대로 재생됐다. 뒤로 갈 때는 걸음을 거꾸로 진행한다.
- 동작 전환: 서기·걷기·달리기·사격·소총 꺼내기 사이에서 자세가 한순간에 바뀌었다. 직전에 그린 자세에서 4틱(0.2초), 사격은 2틱에 걸쳐 이어지도록 했다. 걷기와 달리기는 발 순서도 이어진다. 확정된 한쪽 무릎 전환은 원래 방식을 유지한다.

### 수정 중 함께 고친 것

- 걸으면서 쏘면 다리가 멈춘 채 미끄러졌다. 상체는 사격, 다리는 걷기를 유지한다.
- 가만히 서서 옆을 보면 머리가 몸과 함께 정면에 남아 있었다. 빈손과 소총 모두 머리가 먼저 옆으로 돌아간다.

### 범위와 검증

- `client/BrownieClient.java`, `client/BrownieModel.java`, `client/BrownieMotion.java`만 바꿨다. 3인칭 표시만 달라지며 사격 판정, 탄약, 이동 속도, 충돌 크기, 1인칭 화면은 그대로다. 모델·텍스처·동작 파일도 바꾸지 않았다.
- Linux 클라우드 환경에서 `sh gradlew build` 성공, `sh gradlew runGameTestServer` 14개 통과, `bound_v2/check.py` 통과. 뒤로 걷기는 촬영한 프레임을 앞으로 걷기와 대조해 발 순서가 거꾸로 진행되는 것을 확인했다.
- 프로젝트 사본에 임시 촬영 코드를 넣고 실제 클라이언트에서 채굴, 식사, 웅크린 이동, 점프, 수영, 피격, 사망과 부활, 한쪽 무릎 자세와 사격, 재장전, 장비·소지품 화면, B 전환을 다시 확인했다.
- **사용자 확인 필요.** 실제 조작감, 전환 속도(4틱)와 조준 각도의 취향, 멀티플레이. 계단과 경사에서 발이 지형에 맞춰지지 않는 점, 착용한 방어구가 몸에 표시되지 않는 점은 이번 범위가 아니다.

## R01 사용자 확정 · 2026-12-26

- **완료.** 사용자가 R01을 확정했다. 기본 이동, 소총을 든 이동, 사격 동작, 도구 사용, 귀속 장비 전환을 커밋 9d26680의 상태로 이후 작업의 기준으로 삼는다. 이번에는 문서만 변경했다.
- 멀티플레이, 계단·경사에서의 발 위치 보정, 착용한 방어구의 외형 표시는 확정과 별도로 남아 있다. 방어구 외형은 R06에서 검토한다.
- R00~R04가 완료되어 R05의 선행 조건을 갖췄다. R05는 시작하지 않았다.

## R05-A 탄약 HUD 시안 · 2026-12-26

**사용자 검증 대기.** 숫자 중심(A), 총알 눈금(B), 세로 탄창(C) 세 방향을 실제 게임 HUD 코드로 그려 비교했다. 사용자가 A안에 B안의 눈금을 합치도록 결정했다. [합친 시안](docs/R05-A/ammo_hud.png) · [상태별 화면](docs/R05-A/ammo_hud_states.png)

- 시안 코드는 프로젝트 사본에만 있다. 게임 코드는 바꾸지 않았고 화면의 수치는 예시다. 854×480과 1280×720에서 기존 HUD와 겹치지 않는 것을 확인했다.
- 소총을 꺼냈을 때만 핫바 위에 표시하고 넣으면 숨긴다. 체력, 핫바, 보조 손, 경험치의 위치는 그대로다.
- 배치(핫바 묶음의 왼쪽 위가 원점, HUD 단위): 패널 130×39를 y −42에 둔다. 위 줄은 소총 아이콘 칸 40×18, 2배 크기 장탄 수, 구분선, "예비"와 예비 발수. 아래 줄은 폭 124에 총알 30개(각 3칸, 간격 1칸, 10발마다 1칸 추가)이고, 맨 아래 2칸 높이의 막대가 내구도다.
- 장탄 수는 10발 이하 금색, 5발 이하 빨간색. 총알 눈금은 5발 이하에서 빨간색. 내구도 막대는 회색, 30% 이하 금색, 10% 이하 빨간색.
- 빈 탄창은 눈금 위에 `R 재장전`, 예비 탄약도 없으면 `탄약 없음`을 깜빡인다. R은 실제 키 설정을 따라야 한다. 재장전 중에는 예비 칸에 `재장전 중`을 표시하고 진행에 맞춰 눈금이 찬다.

### R05 나머지 항목 제안 · 미결정

사용자에게 제안한 임시안이며 아직 승인되지 않았다.

- 탄약 제작: 구리 주괴 1개 + 화약 1개 → 탄약 16발.
- 내구도 1,500발, 한 발에 1 감소. 0이 되어도 소총은 사라지지 않고 피해가 절반이 된다. 수리가 R10에서 구현되므로 그 전에 소총을 쓸 수 없게 되는 상황을 피하기 위한 제안이다.

## R05 탄약 HUD·제작·내구도 · 2026-12-26

**사용자 검증 대기.** 사용자가 R05-A 시안과 위에 적은 제작법·내구도 제안으로 구현하도록 지시했다. [HUD](docs/R05/hud.png) · [상태별 화면](docs/R05/states.png) · [제작](docs/R05/craft.png)

### 적용한 내용

- 탄약 HUD: 소총을 꺼내 쓸 수 있을 때만 핫바 위에 표시한다. 넣거나, 핫바 칸을 바꾸거나, B로 끄거나, 물에서 헤엄치면 사라진다. 장탄 수와 내구도는 서버가 보낸 소총 데이터, 예비 탄약은 소지품에서 바로 읽으며 따로 저장하는 값이 없다.
- 시안에서 바꾼 점: 재장전 중 눈금이 0이 아니라 남은 발수에서 시작해 예비 탄약으로 채울 수 있는 만큼만 찬다. 내구도가 0이면 막대 자리를 어두운 빨간색으로 표시한다. 크리에이티브에서는 예비를 ∞로 표시한다. 재장전 안내는 바뀐 키 이름을 따르고 긴 이름은 폭에 맞춘다.
- HUD와 겹치는 R04의 하단 문구(장탄 수, 재장전 중, 재장전 완료, 빈 탄창)는 없앴다. 탄창이 가득 찼을 때와 예비 탄약 없이 R을 눌렀을 때의 문구는 유지했다.
- 탄약 제작: 구리 주괴 1개 + 화약 1개 → 16발. 화약을 얻으면 제작법이 열린다. 수치는 `data/lao_t2_brownie/recipe/rifle_ammo.json`에 있고 데이터 팩으로 바꿀 수 있다.
- 내구도: 바닐라 아이템 내구도 1,500을 사용한다. 실제로 발사한 한 발에 1 감소하고 빈 탄창과 크리에이티브에서는 줄지 않는다. 0이 되면 문구를 한 번 표시하고 피해가 3에서 1.5로 줄어든다. 소총은 부서지지 않는다. 이전 월드의 소총은 내구도가 가득 찬 상태로 시작한다.

### 변경 파일

- `client/AmmoHud.java`(신규), `client/BrownieHud.java`, `client/BrownieClient.java`: HUD 그리기, 자막 위치 조정, 재장전 진행률 연결.
- `RifleAmmo.java`, `BrownieShot.java`, `BoundEquipment.java`, `T2Brownie.java`: 내구도 감소와 저장, 마모 시 피해.
- `data/lao_t2_brownie/`의 제작법과 제작법 해금, 한영 번역. `src/gametest/`에 마모와 제작 검사 추가.

### 검증

- Linux 클라우드 환경에서 `sh gradlew build` 성공, `sh gradlew runGameTestServer` 16개 통과, `bound_v2/check.py` 통과.
- 프로젝트 사본에 임시 검사 코드를 넣고 실제 클라이언트에서 사격, 재장전, 제작, 재접속을 실행해 HUD 숫자와 서버 값을 대조했다. [검사 항목](docs/R05/checks.txt). 자막은 음향 장치가 없어 게임의 자막 표시 함수를 직접 호출해 위치만 확인했다.
- **사용자 확인 필요.** 전투 중 가독성, 제작 비용과 내구도의 체감, 다른 HUD 모드와의 호환성, 멀티플레이.

### 남은 일

- 내구도를 회복하는 방법이 아직 없다. R10의 정비에서 추가한다.
- 탄약 아이콘은 계속 임시 자산이다. 다음 단계인 R06은 시작하지 않았다.

## R05 진행 결정 · 2026-12-26

- **완료.** 사용자가 커밋 a662186의 탄약 HUD, 제작법, 내구도를 일단 그대로 두고 다음 단계로 넘어가기로 했다. 제작 비용과 내구도 1,500은 플레이하면서 조정할 수 있다. 이번에는 문서만 변경했다.
- 멀티플레이와 다른 HUD 모드 호환성은 미확인이다. 소총 수리는 R10까지 없다.

### R06 착수 전 확인한 점

- 선행 조건인 R01과 R03은 완료 상태다. R06은 시작하지 않았다.
- 현재 3인칭 브라우니 모델은 착용한 방어구를 그리지 않는다. 길리슈트 외형은 V2 모델에 맞춰 새로 만들어야 한다.
- 바닐라 1.21.1은 웅크리면 감지 거리를 80%로 줄인다. 전체 착용을 50%로 두면 웅크렸을 때 곱해져 40%가 되므로 기획 후보 두 값이 추가 보정 없이 맞는다. NeoForge의 시야 배율 이벤트로 적용할 수 있다.
- 바닐라 덩굴은 가위로 캐야 아이템으로 나온다. 한 세트에 24개가 필요하다.

## R06-A 길리슈트 시안 · 2026-12-26

**사용자 검증 대기.** 잎 망토, 풀 길리, 경량 위장 세 방향을 먼저 비교했다. 사용자가 도롱이처럼 걸치는 형태를 요청했다. 브라우니의 군복 바지는 색만으로 위장이 되고, 실제 군용 위장복도 머리와 상반신 위주로 가렸다는 이유다. [도롱이 시안](docs/R06-A/dorongi.png)

- 후드와 도롱이 두 부분이다. 긴 줄기를 층층이 겹쳐 어깨에서 허벅지까지 늘어뜨리고 앞은 튼다. 목은 새끼줄로 묶는다. 녹색 줄기에 마른 짚색을 약 20% 섞었다. 바지, 군화, 고글은 그대로 보인다.
- 도롱이는 몸통에, 뒤쪽 아랫단은 재킷 자락 뼈대에 붙였다. 팔은 도롱이 밑에서 따로 움직인다. 걷기, 달리기, 점프, 조준, 재장전, 무릎 쏘기, 엎드리기, 장비 화면에서 모양을 확인했다.
- 조각 117개, 128×128 텍스처 한 장이며 직접 만든 그림이다. 제작 스크립트는 구현하면서 `models/brownie/ghillie/build.py`로 옮겼다. 게임 코드는 바꾸지 않았다.
- **결정 필요.** 기획서의 네 부위(후드 5, 상의 8, 하의 7, 전투화 4, 합계 24개)를 유지할지, 외형에 맞춰 후드와 도롱이 두 부위로 줄일지 정해야 한다. 1인칭 소매와 아이템 그림은 구현할 때 만든다.

## R06 길리 후드와 도롱이 · 2026-12-26

**사용자 검증 대기.** 사용자가 R06-A 시안을 두 부위로 구현하도록 지시했다. 기획서의 네 부위, 덩굴 24개는 후드 5개와 도롱이 8개, 합계 13개로 바꿨다. [착용](docs/R06/worn.png) · [장비 화면](docs/R06/gear.png) · [제작](docs/R06/craft.png)

### 적용한 내용과 잠정 수치

- 투구와 흉갑 칸에 입는 바닐라 방어구 아이템이다. 방어력 1과 2(가죽은 1과 3), 내구도 55와 80(가죽과 같음). 모루에서 덩굴로 수리한다. 하의와 신발 칸에는 다른 방어구를 입을 수 있다.
- 제작은 일반 작업대에서 투구·흉갑과 같은 모양으로 한다. 덩굴을 얻으면 제작법이 열린다. 야전 작업대 연동은 R10에서 정한다.
- 두 부위를 모두 입으면 적대 몹이 새 표적을 찾는 거리가 50%가 된다. 바닐라 웅크리기 80%와 곱해져 40%다. 한 부위만으로는 효과가 없다.
- 브라우니 모델에는 입은 부위만 따로 표시한다. 장비 화면의 모델에도 나타난다. B로 끈 기본 플레이어에게는 간단한 방어구 텍스처를 표시한다. 1인칭 팔은 도롱이가 어깨에 걸치는 형태라 바꾸지 않았다.

### 감지 거리 측정과 예외

실제 클라이언트에서 스스로 움직이는 허스크(탐지 35칸)를 8~34칸에 두고 측정했다.

| 상태 | 알아챈 가장 먼 거리 | 알아채지 못한 가장 가까운 거리 | 계산값 |
|---|---|---|---|
| 맨몸 | 34 | 없음 | 35 |
| 맨몸 웅크리기 | 27 | 29 | 28 |
| 도롱이만 | 34 | 없음 | 35 |
| 후드와 도롱이 | 17 | 19 | 17.5 |
| 후드와 도롱이, 웅크리기 | 13 | 15 | 14 |

- 좀비, 스켈레톤, 크리퍼, 거미, 피글린, 약탈자는 자동 검사에서 같은 비율을 확인했다.
- 이미 쫓는 몹은 계속 쫓고, 공격받은 몹은 거리와 관계없이 반격한다. 바닐라가 이때 시야 배율을 쓰지 않기 때문이다.
- 제외: 보스(엔더 드래곤, 위더), 늑대·철 골렘 등 적대 몹이 아닌 대상. 워든은 진동과 냄새로 찾으므로 영향이 없다(게임 소스로 확인, 실제 대면은 시험하지 않음).

### 변경 파일

- `Ghillie.java`(신규), `T2Brownie.java`: 방어구 등록과 감지 거리.
- `client/BrownieModel.java`: 부위별 옷 표시. `geo/ghillie_hood.geo.json`, `geo/ghillie_cape.geo.json`은 브라우니 뼈대 이름을 그대로 써서 Blockbench에서 열 수 있다.
- `models/brownie/ghillie/build.py`: 형상, 텍스처, 아이템 그림을 만드는 스크립트. `--check`로 게임 파일과 비교한다.
- 제작법, 제작법 해금, 방어구 태그, 한영 번역. `src/gametest/`의 `GhillieTests.java`.

### 검증

- Linux 클라우드 환경에서 `sh gradlew build` 성공, `sh gradlew runGameTestServer` 21개 통과, `ghillie/build.py --check`와 `bound_v2/check.py` 통과. 은신 배율을 1로 바꾸면 관련 검사 두 개가 실패하는 것도 확인했다.
- 실제 클라이언트에서 작업대 제작, 장비 화면 착용, 부위별 외형, 사격과 엎드리기, B 전환을 확인했다. [검사 항목](docs/R06/checks.txt)
- **사용자 확인 필요.** 실제 전투에서의 은신 체감, 방어력과 내구도, 아이템 그림, 멀티플레이. 마법을 부여해도 브라우니 모델에는 반짝임이 표시되지 않는다.
- 다음 단계인 R07은 시작하지 않았다.

## R06 사용자 확정 · 2026-12-26

- **완료.** 사용자가 커밋 aa5e465의 길리 후드와 도롱이를 확정했다. 두 부위 구성, 덩굴 13개, 방어력 1과 2, 감지 거리 50%와 웅크리기 40%를 이후 작업의 기준으로 삼는다. 이번에는 문서만 변경했다.
- 멀티플레이, 워든 실제 대면, 마법 부여 반짝임, 다른 방어구의 외형 표시는 확정과 별도로 남아 있다.
- R00~R06이 완료되어 R07의 선행 조건을 갖췄다. R07은 시작하지 않았다. 침낭 제작 재료는 기획서에 정해져 있지 않다.

## R07-A 군용 침낭 시안 · 2026-12-26

**완료.** 사각 누빔, 머미형, 매트와 위장무늬 세 방향을 게임 화면으로 비교했다. 사용자가 군대에서 쓰던 침낭 사진을 보내 그 모양으로 다시 만들었다. 회녹색 한 가지 색, 작은 얼굴 구멍, 가운데 지퍼 덮개, 발치의 묶음 끈, 끈 두 줄로 묶은 말이가 특징이다. 사용자는 고글까지 두건에 넣고 얼굴만 내놓는 1안을 골랐다. [시안](docs/R07-A/sleeping_bag.png) 사용자가 보낸 사진은 저장소에 넣지 않았다.

## R07 군용 침낭 · 2026-12-26

**사용자 검증 대기.** 사용자가 1안과 함께 제시한 제작법, 회수, 부활 지점 규칙으로 구현하도록 지시했다. [게임 화면](docs/R07/sleep.png) · [제작](docs/R07/craft.png)

### 방식

- `SleepingBag`은 바닐라 `BedBlock`을 상속한다. 설치, 취침, 밤 넘기기, 부활 위치 찾기, 몹이 가까울 때 등의 취침 제한은 바닐라 코드를 그대로 쓴다. 텐트와 무관하게 동작하므로 R09에서 블록을 그대로 놓으면 된다.
- 바닐라 침대는 부순 뒤 같은 자리에 다시 놓으면 자지 않아도 부활 지점이 살아난다. 침낭은 머리 쪽 블록이 사라지는 순간 그 위치를 부활 지점으로 쓰는 접속 중인 플레이어의 등록을 해제하고 채팅으로 알린다. 위치와 차원이 모두 같을 때만 해제하며 `/spawnpoint`로 정한 지점은 건드리지 않는다.
- 부활 지점은 바닐라처럼 하나뿐이다. 침낭에서 자면 이전 침대 등록을 대신하고, 침낭을 걷어도 이전 침대로 돌아가지 않는다. 그때는 월드 기본 지점에서 부활한다.
- 네더와 엔드에서 누우면 바닐라 침대처럼 폭발한다. 침낭은 사라지고, 오버월드의 부활 지점은 유지된다.
- 침대와 다른 점: 튕기지 않고 낙하 피해를 절반으로 줄이지 않는다. 주민은 자기 침대로 쓰지 않고 고양이도 눕지 않는다.

### 자는 모습

- 지금까지는 잠들면 V2 대신 기본 플레이어가 보였다. 이제 침낭과 일반 침대 모두에서 V2가 눈을 감고 눕는다. 눈동자 뼈대를 숨기고 눈꺼풀을 내린 뒤 얼굴 텍스처의 피부색으로 눈 자리를 메운다. 원본 텍스처와 모델은 바꾸지 않았다.
- 침낭에서는 얼굴과 머리카락만 보이고 고글, 길리슈트, 다리는 그리지 않는다. 일어나면 그대로 돌아온다. 사람이 누우면 침낭이 부푼 모양으로 바뀐다.
- B로 끈 기본 플레이어와 다른 플레이어도 침낭에서는 머리만 그린다. 바닐라의 눕는 자세가 침대 높이와 길이에 맞춰져 있어 발이 침낭 밖으로 나오기 때문이다.

### 변경 파일

- `SleepingBag.java`(신규), `T2Brownie.java`: 블록과 아이템 등록, 부활 지점 해제. 크리에이티브의 기능 블록 탭에 넣었다.
- `client/BrownieClient.java`, `client/BrownieModel.java`: 자는 모습.
- `models/brownie/sleeping_bag/build.py`: 블록 모델 4개, 텍스처, 아이템 그림을 만드는 스크립트. `--check`로 게임 파일과 비교한다. 침낭 그림은 직접 만든 것이며 임시 자산이 아니다.
- 블록 상태, 제작법, 제작법 해금, 전리품, 한영 번역. `src/gametest/`의 `SleepingBagTests.java`.

### 검증

- Linux 클라우드 환경에서 `sh gradlew build` 성공, `sh gradlew runGameTestServer` 30개 통과. 차원 확인, 부활 지점 해제, 튕김 방지 코드를 일부러 망가뜨리면 해당 검사가 실패하는 것도 확인했다. `sleeping_bag/build.py --check`, `ghillie/build.py --check`, `bound_v2/check.py` 통과.
- 실제 클라이언트에서 제작, 설치, 낮과 밤의 사용, 밤 넘기기, 사망 후 부활, 회수, 재설치, 월드 저장 후 다시 열기, 네더 폭발을 확인했다. [검사 항목](docs/R07/checks.txt)
- **사용자 확인 필요.** 외형과 색, 제작 비용, 1인칭으로 누웠을 때의 시점.
- 확인하지 못한 것: 소리, 멀티플레이, 엔드에서의 폭발(같은 바닐라 규칙이며 네더만 시험). 접속하지 않은 플레이어의 등록은 해제하지 못하므로, 멀티플레이에서 그사이 같은 자리에 침낭을 다시 놓으면 바닐라 침대처럼 되살아난다.
- 다음 단계인 R08은 시작하지 않았다.

## 작업별 기록 양식
- 단계 / 날짜:
- 상태:
- 변경 파일 및 역할:
- 실제 실행한 명령 및 결과:
- 수동 검증 결과 또는 사용자 확인 필요 항목:
- 확정된 결정 / 임시 수치:
- 미해결 사항 / 자산:
- Git 커밋 또는 백업(있는 경우):

## R00 개발 환경 구축 · 2026-12-11

- 상태는 **사용자 검증 대기**다. 작업 시작 시 네 지침·기획 파일을 읽고 실제 파일 목록을 확인했다. 모드 소스와 기존 빌드 설정은 없었으며, 최초 `git status --short --branch`는 저장소가 없다고 반환했다. R00 지침에 따라 `git init`으로 이 폴더에만 저장소를 만들었다. 커밋과 원격 저장소는 없다.
- 개발 조합은 Minecraft Java Edition 1.21.1, NeoForge 21.1.265, Oracle JDK 21.0.13.0.3+1-LTS-2 (64비트), Gradle 9.2.1, ModDevGradle 2.0.149다. 전역 Gradle 실행 파일은 발견되지 않아 프로젝트 래퍼를 사용했다. Git은 2.56.0.windows.4다.
- 임시 표시명은 `T-2 Brownie`, 프로젝트 내 중복 없는 내부 ID 후보는 `lao_t2_brownie`, 테스트 빌드 버전은 `0.1.0-r00`이다. MC와 로더 버전은 재현을 위해 정확한 값으로 지정했다. 이 조합의 사용자 채택 여부는 인게임 검증 뒤 결정한다.
- `settings.gradle`, `gradle.properties`, `build.gradle`은 프로젝트 이름·버전·컴파일·클라이언트 실행을 설정한다. `gradlew`, `gradlew.bat`, `gradle/wrapper/`는 로컬 실행기다. 공식 1.21.1 MDK에서 스크립트를 가져왔고, 래퍼 JAR은 Gradle의 9.2.1 공식 SHA-256과 대조했다. 배포 ZIP 체크섬도 설정했다. `TEMPLATE_LICENSE.txt`에는 MDK의 고지를 보존했다. `.gitignore`는 개발 월드·빌드 산출물·로컬 설정을 제외한다.
- `src/main/java/dev/lastorigin/brownie/T2Brownie.java`에서 `lao_t2_brownie:test_card` 하나를 등록해 기존 재료 탭에 연결했다. `src/main/resources/META-INF/neoforge.mods.toml`은 모드 정보, `assets/lao_t2_brownie/` 아래 언어 및 아이템 모델 JSON은 한·영 이름과 종이 아이콘을 제공한다. 아이콘은 바닐라 리소스를 직접 참조한다. 외부 이미지·임시 브라우니 모델·원작 Idle은 없다.
- `README.md`에 Windows 실행 방법, 정상 결과, 오류 로그, 후속 호환성의 출처를 기록했다. 실제 NeoForge 21.1.265 소스에서 플레이어 본체·1인칭 팔·모델 레이어 API를 확인했다. playerAnimator의 1.21.1 NeoForge 배포본과 아이템 상태·서버 통신 API, 동 버전 총기 모드 배포 사례를 확인했다. 외부 모드는 추가하지 않았다. 실제 브라우니 자산·애니메이션·총기 조합은 미검증이다.
- `java -version`, `javac -version`, `.\gradlew.bat --version`으로 도구 버전을 확인했다. `.\gradlew.bat tasks --all`에서 `build`, `check`, `test`, `runClient` 등록을 확인했다. `.\gradlew.bat build --console=plain`은 3분 33초 후 성공했다. `compileJava`, `processResources`, `jar`가 실행됐다. 단위 테스트 소스가 없어 `test`는 `NO-SOURCE`다. 회귀 검사 대상인 기존 모드 기능은 없었다.
- PowerShell의 `System.IO.Compression.ZipFile`로 빌드 JAR 안의 클래스·모드 이름/ID/버전·MC/로더 요구 버전·한/영 번역·종이 모델 참조를 대조해 통과했다. 게임 1.21.1의 클라이언트 JAR에서도 해당 종이 모델과 텍스처가 존재했다. 결과물은 `build/libs/lao_t2_brownie-0.1.0-r00.jar`다.
- `.\gradlew.bat runClient --console=plain`으로 개발 클라이언트가 실행됐다. `run/logs/latest.log`의 Mod List에서 Minecraft 1.21.1, NeoForge 21.1.265, T-2 Brownie 0.1.0-r00를 확인하고 타이틀 화면까지 직접 확인했다. Mods 버튼을 누르는 단계에서 사용자의 Esc 입력으로 화면 조작이 중지됐다. 모드 상세 화면, 새 월드에서의 카드 검색·지급 및 정상 종료는 사용자 확인이 필요하다. R01 이후는 미착수다.

## R01-A/B 원작 조사·참고 JAR 분석·검사용 골격 · 2026-12-11

- **R01-A/B 진행 중.** 사용자가 R00 환경 구축 완료를 알리고 A/B를 지정했다. 원작 조사와 참고 JAR 분석을 수행했고 기술 검사용 골격을 제작했다. 목표인 브라우니 외형·전용 텍스처·캐릭터 검토 이미지는 미제작이다. 골격의 편집기 확인을 캐릭터 승인으로 간주하지 않았다.
- 브라우니 원작 분석(로컬 전용 `docs/BROWNIE_REFERENCE_ANALYSIS.md`)과 자료 목록(로컬 전용 `references/brownie/SOURCES.md`)에 스킨 0 전신, 게임 도감, 배치 화면, 일본 공식 SD 초상 총 4장의 출처와 관찰 내용을 기록했다. 원작 Idle 연속 프레임과 후면 자료는 미확보다.
- 미야비 분석(로컬 전용 `docs/MIYABI_ANALYSIS.md`)과 측정 스크립트(로컬 전용 `references/miyabi/measure_miyabi.py`)를 추가했다. 다운로드 폴더의 제공 JAR를 읽어 전체 82본·204큐브, 본체와 복장 42본·108큐브, 애니메이션 45개 및 텍스처 2장(각 500×200)을 검증했다. 실행 명령은 `py references/miyabi/measure_miyabi.py "$env:USERPROFILE/Downloads/zzz-1.0.3-forge-1.20.1.jar"`다. 분석 전후 원본 해시가 일치했다.
- [골격과 검토 이미지](models/brownie/placeholder_rig/)에 편집본, 교환용 Geometry, 검사용 텍스처, 네 시점 PNG와 검사 스크립트를 추가했다. [제작 보고서](docs/BROWNIE_MODEL_REPORT.md)에 가정한 피벗과 사용자 자산 연결 방법을 적었다. 양쪽 팔꿈치·무릎을 분리했고 머리카락·눈·장비 부착 그룹은 비어 있다.
- Blockbench 5.2.4에서 편집본을 직접 열어 골격과 색상을 확인했다. `py models/brownie/placeholder_rig/verify_rig.py` 결과 22본·31표식·186면, 네 힌지 검사 통과. 네 시점 PNG도 확인했다. 실제 캐릭터의 관절 간섭, 애니메이션 재생과 게임 내 표시는 미검증이다.
- `.\gradlew.bat tasks --all --offline --console=plain`에서 build/check/test/runClient 등록 확인. `.\gradlew.bat build --offline --console=plain` 성공(4개 UP-TO-DATE, test NO-SOURCE). R00 JAR의 클래스·모드 메타데이터·종이 카드 모델·한/영 번역·CRC 검사 통과. Java 코드, Gradle 설정과 필수 의존성에 변경 없음. 기존 월드 실행, 커밋, 원격 푸시 없음.
- R01-C와 R01-D는 미착수다. 브라우니 외형을 갖춘 편집본과 사용자 승인이 필요하다.

## R01-A/B 사용자 제공 브라우니 본체 편집 · 2026-12-11

- **사용자 검증 대기.** 바탕화면의 `T2_Brownie_R01_Blockbench.zip`에서 실제 모델·텍스처·분리된 무기를 확인하고 편집본을 제작했다. 기존 89큐브를 보존하고 손목·발목 4개 본을 추가했다. 앞머리·눈·볼·입과 부츠 내부 겹침을 조정했다.
- [본체 폴더](models/brownie/)에 bbmodel·PNG·Geometry, 분리된 무기 원본 3개 및 [네 방향 이미지](models/brownie/previews/four_views.png)를 저장했다. 변경 및 검증 범위는 [제작 보고서](docs/BROWNIE_MODEL_REPORT.md) 참조.
- Blockbench 5.2.4에서 편집본의 텍스처와 신체 표시 확인. 최종 저장 파일 검사에서 31본·89큐브·534개 면 UV 범위 및 중복, 모델 간 좌표·회전·부모, 내장/외부 PNG, 원본 ZIP 무결성과 무기 파일 바이트 비교 통과. 최종 네 방향을 렌더링해 시각 검토했다.
- `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat build --offline --console=plain` 성공. test NO-SOURCE. Java/Gradle 설정 변경 없음. 캐릭터 승인, 인게임 표시, 동작 중 간섭은 미검증. R01-C/D 미착수.

## R01-C1 기본 이동 애니메이션 · 2026-12-12

- **사용자 검증 대기.** 바탕화면의 최종 A/B ZIP을 `backups/r01_c1/`에 그대로 백업하고 [C1 작업 폴더](models/brownie/r01_c1/)에서 작업했다. 기준 모델과 비교해 애니메이션을 제외한 모든 JSON 값이 같다. Geometry와 PNG의 원본 바이트도 일치한다.
- [편집본](models/brownie/r01_c1/brownie_animated.bbmodel)에 idle 3초, walk 0.8초, sprint 0.5초, crouch 1초를 추가했다. 모두 제자리 반복이다. [Bedrock 1.8.0 애니메이션](models/brownie/r01_c1/brownie.animation.json), 모델·텍스처 복사본과 [GIF 4개](models/brownie/r01_c1/previews/)를 함께 제공했다.
- 미야비 이동 클립 실측(로컬 전용 `references/miyabi/LOCOMOTION.md`)에 원본 JAR의 길이·시간 키·관절 및 전환 분석 범위를 기록했다. 브라우니 제작 보고서(로컬 전용 `docs/BROWNIE_ANIMATION_REPORT.md`)에 31개 본의 이름·피벗·부모, 편집 범위 및 사용자 확인 방법을 기록했다.
- `node r01c_native.cjs`(임시 검증 도구)로 설치된 Blockbench 5.2.4 Animate 모드에서 네 클립별 실시간 재생 및 루프 복귀 확인. 클립별 121개 시점에서 양 발·접지, 손과 아래팔 대 몸통, 부착점, 루프 양 끝 변환 확인. 걷기 최대 지면 침범 0.0036 모델 단위 이내, 달리기 0.0229 이내. `py r01c_package_preview.py`(임시 검증 도구)로 편집기 내보내기와 키값 비교, GIF 출력 및 재생 시간 재검사 통과.
- `.\gradlew.bat tasks --all --offline --console=plain`, `.\gradlew.bat build --offline --console=plain` 성공. 빌드 작업 4개 UP-TO-DATE, test NO-SOURCE. 실제 Minecraft/GeckoLib 재생, 상태 간 전환, 모든 파츠의 연속 충돌은 미검증이다. C2/D는 시작하지 않았다.

## 소총을 든 브라우니 이동 · 2026-12-12

- **사용자 검증 대기.** 제공 ZIP의 소총 15큐브·5본·128×128 텍스처를 분석하고 C1에서 분기한 [무장 모델 폴더](models/brownie/rifle_movement/)에 편집본, Geometry, 텍스처, 무장 이동 JSON, GIF 4개를 제작했다. [제작·검증 보고서](docs/BROWNIE_RIFLE_MOVEMENT.md)에 배율과 부착 위치, 기본 무장 표시 범위를 기록했다.
- 네 동작은 idle 3초, walk 0.8초, sprint 0.5초, crouch 1초다. 오른손 부착점 아래의 소총에 맞춰 왼손까지 키프레임으로 연결했다. 소총이 결합된 기본 자세는 재생 전에도 적용된다. 원본 ZIP, 비무장 편집본, 기존 게임 코드는 유지했다.
- 임시 검증 도구 `node rifle_movement_native.cjs`로 Blockbench 5.2.4에서 네 클립을 재생·반복하고 클립당 121개 시점을 검사했다. 소매와 복부의 초기 겹침을 수정했다. 최종 왼손 기준점 오차 최대 0.0105 미만, 검사한 소총 주요 파츠와 몸통·머리·허벅지의 경계 상자 침범은 0이다. `py rifle_movement_export.py`로 도안 및 624면 UV, GIF 반복, 본 이름과 C1 하체 트랙 보존을 검증했다.
- 프로젝트 루트의 `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat build --offline --console=plain` 성공. 단위 테스트 NO-SOURCE. 인게임 기본 아이템 지급·플레이어 렌더링·사격 기능은 미구현이다.

## R01-C1 소총 휴대 이동 재편집 · 2026-12-12

- **사용자 검증 대기.** BlockBenchMCP 1.11.2의 `set_keyframes`로 기존 네 클립을 별도 사본에서 편집했다. 걷기와 달리기의 접지 구간, 상체의 체중 이동, 머리와 소총의 반응 시차를 조정했다. 웅크리기 호흡은 2.4초로 늘렸다. [검토 보고서](docs/BROWNIE_RIFLE_MOVEMENT_POLISH.md)
- [모델 및 GIF](models/brownie/rifle_movement_polished/)를 Blockbench 5.2.4에서 재생했다. 클립마다 241개 시점을 검사했다. 왼손 지지점 오차는 최대 0.0015 모델 단위 미만이었고, 네 클립 모두 루프 양 끝의 본 변환이 일치했다. 기존 Geometry와 PNG는 바이트 단위로 같다.
- `.\gradlew.bat tasks --all --offline --console=plain` 및 `.\gradlew.bat build --offline --console=plain` 성공. 단위 테스트는 NO-SOURCE이며 마인크래프트 내 재생과 상태 전환은 미검증이다.

## 사격 모션 세 가지 · 2026-12-12

- **사용자 검증 대기.** [통합 모델](models/brownie/rifle_shooting/brownie_rifle_equipped.bbmodel)에 서기, 달리기, 엎드리기 사격을 추가했다. 무장 이동 수정본의 기존 4개 클립과 모델, 텍스처를 대조했다. [세 자세 미리보기](models/brownie/rifle_shooting/previews/overview.gif) · [검증 기록](docs/BROWNIE_SHOOTING_ANIMATIONS.md)
- 임시 검증 도구 `node render.cjs`로 Blockbench 5.2.4에서 새 클립의 재생과 반복을 검사하고 클립당 241개 시점을 측정했다. `node export_shots.cjs`로 BlockBenchMCP 1.11.2에서 7개 클립을 조회하고 내보냈다. `py package.py`로 JSON, 기본 형상, 텍스처, GIF 주기를 검증했다.
- 프로젝트 루트의 `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat build --offline --console=plain` 성공. 단위 테스트 NO-SOURCE. 실제 발사 처리, 플레이어 자세 전환과 인게임 재생은 별도 작업이다.

## 인게임 사격 조작과 내레이터 설정 · 2026-12-12

- **사용자 검증 대기.** `src/main/java/dev/lastorigin/brownie/`의 T2Brownie와 BrownieShot에서 서버 수신 처리, 사격 간격 및 적대 몹 피해를 구현했다. 표적과 블록 충돌 판정은 서버의 Minecraft API를 사용한다. 현재 테스트값은 32블록, 기본 피해 5, 서기·엎드리기 8틱, 달리기 5틱이다. 탄약 소모는 없다.
- `client/BrownieClient.java`와 `client/BrownieModel.java`에서 현재 플레이어의 3인칭 모델과 1인칭 소총을 렌더링한다. `src/main/resources/assets/lao_t2_brownie/`에 104큐브·36본 Geometry, 7개 클립, PNG 및 한국어·영어 키 이름을 넣었다. 기존 개발 환경과 모드 ID를 사용하며 추가 라이브러리는 필요 없다.
- 초기 V·G 조작은 아래 사격 입력 변경으로 대체됐다. B는 기본 플레이어와 브라우니 전환이다. 주 손에 아이템을 들면 기본 렌더링과 아이템 조작으로 돌아간다.
- 이 프로젝트의 로컬 `run/options.txt`에서 `narrator:0`, `narratorHotkey:false`, `onboardAccessibility:false`를 확인했다. 설정은 이 개발 인스턴스에 적용되고 JAR에는 포함되지 않는다.
- `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat build --offline --console=plain` 성공. Gradle 단위 테스트는 NO-SOURCE다. 임시 Gradle 초기화 스크립트로 분리한 게임 폴더에서 `runClient --offline`을 실행해 새 평지 월드와 키 매핑 입력을 자동화했다. 첫 시도에 시점이 움직여 바닥에 맞았고, 시점을 고정한 재시험에서는 세 사격 후 좀비 체력이 20 → 15.3 → 10.6 → 5.9로 변했다. 이동 중 연속 입력, 1인칭 소총, 3인칭 세 자세, B 전환, 내레이터 OFF를 확인했다. 최종 일반 빌드의 JAR에서 임시 검사 클래스가 제외되고 7개 클립과 키 번역이 포함된 것을 검증했다.
- 엎드리기는 표시 자세만 바뀐다. 카메라 높이와 충돌 상자는 바닐라 규칙을 따른다. 멀티플레이 외형 동기화, 저장 후 재접속·사망 회귀 검사는 미검증이다. 문제 발생 시 `run/logs/latest.log`를 확인한다.

## 사격 입력 변경 · 2026-12-12

- **사용자 검증 대기.** `BrownieClient.java`에서 V 방식의 자세 순환과 G 전용 입력을 제거했다. 한국어·영어 키 설정에는 새 Z 엎드리기 전환과 기존 B 모드 전환이 표시된다. Z를 다시 누르면 일반 자세로 복귀한다.
- 주 손을 비운 브라우니는 마인크래프트 공격/파괴 입력을 사용한다. 기본 왼쪽 클릭은 한 발, 누르고 있으면 연속 사격이다. 같은 클릭이 기본 공격이나 채굴로 중복 처리되지 않도록 했다. 주 손에 아이템이 들어오면 기존 아이템 조작이 우선한다.
- 엎드린 동안에는 엎드려 사격을 유지한다. 일반 자세에서는 기본 질주 상태가 켜져 있을 때만 달리며 사격한다. `BrownieShot.java`에서도 서버의 질주 여부를 확인해 사격 간격을 적용한다.
- `.\gradlew.bat tasks --all --offline --console=plain` 및 `.\gradlew.bat build --offline --console=plain` 성공. 단위 테스트는 NO-SOURCE다. 별도 폴더에서 `runClient --offline`과 임시 테스트 코드로 새 월드 두 개를 실행했다. 게임 키 매핑에 왼쪽 클릭과 Z 입력을 보내 단발·연속 사격 및 엎드리기 전환을 확인했다. 첫 월드에서 전리품을 주워 기본 플레이어로 복귀한 뒤 두 번째 월드에서는 몹 전리품을 꺼 빈손으로 걷기와 질주 시의 서로 다른 사격 모션을 확인했다. 빈손 사격 중 잔디 블록이 남았고 철 삽으로는 채굴됐다. 최종 JAR에서 새 키 번역 및 임시 검사 클래스 제외를 확인했다.

## R02 기본 전술 HUD · 2026-12-12

- **사용자 검증 대기.** 사용자가 지정한 배치에 따라 왼쪽 아래에 초상화와 체력·흡수 체력·방어력·허기를, 오른쪽 아래에 실제 9칸 핫바와 보조 손·레벨·경험치를 배치했다. 오른쪽 인벤토리는 평소 화면에 표시되는 핫바로 해석했다. 전체 인벤토리는 기존 E 키로 연다.
- `BrownieClient.java`의 모드 활성 상태를 `BrownieHud.java`에서 사용한다. 주 손에 아이템을 들어도 브라우니 모드를 켠 동안 HUD가 유지된다. B로 끄거나 관전·탑승·수면 상태 또는 채팅 입력 중이면 기본 UI를 쓴다. 크리에이티브에서는 경험치 줄을 생략한다.
- `assets/lao_t2_brownie/textures/gui/tactical.png`와 `.mcmeta`에 전용 패널, 숫자, 아이콘을 담았다. 초상화는 사용자 제공 모델 기반의 `models/brownie/rifle_shooting/brownie_rifle_equipped.bbmodel`을 Blockbench 5.2.4로 렌더링했다. 무기·탄약 HUD는 R05 범위다.
- 프로젝트 루트에서 `.\gradlew.bat tasks --all --offline --console=plain`, `.\gradlew.bat build --offline --console=plain` 성공. 단위 테스트 소스는 없다. 임시 Gradle 초기화 스크립트로 `runClient --offline`을 실행하고 별도 테스트 월드에서 확인했다. 854×480과 1280×720, GUI 배율 1·2·3에서 배치를 점검했다. 숫자키 4와 마우스 휠로 선택 인덱스가 3에서 4로 바뀌었다. 피해·회복 시 체력 16 → 4 → 20, 흡수 체력 +4를 확인하고 이름과 흡수 숫자 겹침을 수정했다. F1 숨김, B 전환, 크리에이티브와 관전 전환을 확인했다.
 
## R01·R02 소지품 표시, 수영, 세 줄 핫바와 산소 표시 · 2026-12-12

- **사용자 검증 대기.** 이전 빈손 장비 사용 규칙과 가로 9칸 HUD를 변경했다. `T2Brownie.java`, `BrownieShot.java`, `client/BrownieClient.java`에서 외형 표시와 장비 사용을 분리했다. 사용자 선택에 따라 주 손에 기존 브라우니 테스트 카드가 있을 때만 장비를 표시한다. 물에 떠 있거나 수영할 때는 카드를 일반 아이템처럼 표시한다. 빈손은 기본 채굴·공격 입력을 사용한다.
- `client/BrownieModel.java`에서 일반 소지품을 손에 표시하고 수면에서 팔다리로 균형을 잡는 자세와 수영 시 몸 기울기·팔 젓기·교차 발차기를 추가했다. 수영은 게임 상태에 맞춰 코드로 계산한다. `assets/lao_t2_brownie/animations/brownie_unarmed.animation.json`은 R01-C1 비무장 4개 동작을 다시 사용한다. 기존 모델과 텍스처는 그대로다.
- `client/BrownieHud.java`는 실제 선택 칸에 따라 1~3, 4~6, 7~9 중 한 묶음을 세로로 그린다. 번호와 아이콘, 수량, 이름을 표시한다. 긴 이름은 말줄임 처리한다. 보조 손과 레벨·경험치는 별도로 유지한다. 산소는 바닐라 AIR_LEVEL 레이어를 왼쪽 아래 체력 패널 위로 옮겼다. 호흡 규칙과 저장 슬롯은 변경하지 않았다.
- 프로젝트 루트에서 `.\gradlew.bat tasks --all --offline --console=plain` 및 `.\gradlew.bat build --offline --console=plain` 성공. 첫 빌드의 말줄임표 문자 인코딩 오류를 고친 뒤 재빌드했다. 단위 테스트는 NO-SOURCE다. Python으로 11개 동작의 본 이름, 비무장 원본과의 일치, 최종 JAR의 리소스 및 임시 검사 클래스 제외를 확인했다.
- 별도 디렉터리에서 임시 초기화 스크립트와 `runClient --offline`으로 새 월드 세 개를 차례로 검사했다. 1280×720 GUI 배율 2·3에서 아이템 선택, 음식 사용, 1·3인칭 빈손과 카드 전환, 물속 대기와 수영, 산소 감소와 B 전환을 확인했다. [산소 표시](docs/previews/brownie_r02_breath.png) · [수영](docs/previews/brownie_r02_swim2.png) · [1~3](docs/previews/brownie_r02_food.png) · [4~6](docs/previews/brownie_r02_block.png) · [7~9](docs/previews/brownie_r02_firstempty.png)
- 기존 사용자 월드는 열지 않았다. 이번 변경 후 휠 입력, 모든 특수 아이템의 자세, 멀티플레이는 확인하지 않았다. 다음 단계는 진행하지 않았다.

## R02 방어력·허기 아이콘 · 2026-12-12

- **사용자 검증 대기.** `client/BrownieHud.java`에서 왼쪽 패널의 수치와 위치를 유지하고 기본 갑옷과 허기 아이콘을 게임 리소스에서 불러온다. 마인크래프트와 같은 순서로 허기 테두리와 채움을 그린다.
- 별도 새 월드 두 개에서 `runClient --offline`으로 검사했다. 철 흉갑 방어력 6, 허기 14, [허기 효과 시 아이콘 변경](docs/previews/brownie_r02_out.png)을 확인했다. 위의 검토용 화면 5장을 최신 실행 결과로 갱신했다. `.\gradlew.bat build --offline --console=plain` 성공, test NO-SOURCE. 최종 JAR에서 아이콘 참조 5종과 임시 검사 클래스 제외를 확인했다.

## R01 브라우니 직선형 모델 v2 · 2026-12-12

- **사용자 검증 대기.** [이전 모델과 비교](models/brownie/blocky_v2/previews/before_after.png) · [네 방향](models/brownie/blocky_v2/previews/four_views.png) · [게임 화면](models/brownie/blocky_v2/previews/game_front.png). 기존 제공 모델과 R01 작업본은 보존했다. 본체의 자체 회전 큐브를 49개에서 눈썹·속눈썹 4개로 줄였다. 몸통·재킷·허벅지의 폭과 깊이, 단발과 고글의 높이를 층별로 조절했다.
- `models/brownie/blocky_v2/`에 body(142큐브·31본·4동작), equipped(157큐브·36본·7동작) 별도 편집본, PNG, Geometry, 동작, 미리보기, README 및 제작·검사 스크립트를 저장했다. `models/brownie/Brownie_Blocky_v2_Review.zip` 20개 항목 CRC 정상. 원본 텍스처·본 계층·기존 동작 및 별도 장비는 유지했다. HUD 초상화는 기존 버전이다.
- 해당 폴더의 `py shape.py`, `py review.py`, `py -B check.py`를 실행했다. 두 기존 내보내기 파일의 부동소수점 표기 차이를 확인하고 좌표 오차 1e-10 미만을 허용해 검사 통과. UV 범위·면적, UUID, 연결, 본과 애니메이션, 텍스처 및 리소스 팩 내용 확인. Blockbench GUI에서 직접 재개방은 미실행.
- `.\gradlew.bat tasks --all --offline --console=plain`, 별도 임시 init.gradle로 `runClient --offline` 두 번과 일반 `.\gradlew.bat build --offline --console=plain` 성공. 첫 월드에서 기본 모드가 우선 적용돼 리소스 순서를 수정했다. 두 번째 월드에서 file/Brownie_Blocky_v2.zip 로드와 앞·뒤·웅크리기 확인. 걷기·달리기·장비 자세는 별도 렌더로 확인했다. test NO-SOURCE, 최종 JAR에 임시 테스트 클래스 없음.
- 프로젝트 개발 인스턴스의 `run/resourcepacks/Brownie_Blocky_v2.zip`을 `run/options.txt`에서 모드 리소스보다 우선하도록 설정했다. 변경 전 파일은 `backups/blocky_v2/options.txt`에 보관했다. 설정 → 리소스 팩에서 해제 가능. 원본 JAR에 새 형상을 내장하지 않았다. 사용자 월드는 열지 않았고 다음 단계로 진행하지 않았다.

## 현 단계 마지막 패치 — 직선형 V2 기본 적용 및 HUD 반영 · 2026-12-12

- **모델 확정 완료 / HUD 사용자 검증 대기.** 사용자가 V2를 현 단계 최종 모델로 승인했다. 다음 단계 개발은 중단한 상태로 유지한다.
- `src/main/resources/assets/lao_t2_brownie/geo/brownie.geo.json`에 확정된 `models/brownie/blocky_v2/equipped/brownie.geo.json`을 적용했다. `run/options.txt`는 검토용 팩 적용 전과 같은 내용으로 복원했다. 팩 파일은 그대로 두었다. 수정 전 Geometry, 아틀라스, 실행 설정과 JAR은 `backups/blocky_v2/final/`에 보관했다.
- `models/brownie/blocky_v2/review.py`의 초상화 렌더와 `PackPortrait.java`로 `textures/gui/tactical.png`의 초상화만 변경했다. 제작법은 해당 폴더 README에 기록했다. 수치·핫바·조작·애니메이션·개발 환경·모드 버전은 유지했다.
- `py -B models/brownie/blocky_v2/check.py`, `.\gradlew.bat tasks --offline --all --console=plain`, 별도 임시 init.gradle을 사용한 `runClient --offline`, 일반 `.\gradlew.bat build --offline --console=plain` 성공. test NO-SOURCE. 별도 새 월드에서 두 리소스 모두 mod/lao_t2_brownie로 로드됨을 확인했다. [GUI 2](docs/previews/brownie_v2_final_game_front.png) · [GUI 3](docs/previews/brownie_v2_final_game_gui3.png) · [웅크리기](docs/previews/brownie_v2_final_game_crouch.png)
- ZIP 검사 및 이전 JAR과의 내용 비교에서 게임용 형상과 HUD 아틀라스 두 파일만 바뀌었다. 임시 검사 클래스는 포함되지 않았다. 기존 플레이 월드와 외부 게시물은 변경하지 않았다.

## V0.1 진척도 점검 · 2026-12-13

- 이전 기획·R00·R01/R02 대화와 현재 코드, JAR, Git 상태를 대조했다. 이 기록만 추가했다. 단계 상태는 유지하며 다음 단계는 시작하지 않았다. Git은 첫 커밋 전이다.
- `py -B models/brownie/blocky_v2/check.py` 통과. Python zipfile로 JAR의 CRC, 소스와 assets 9개 일치, V2 형상 일치와 동작 4+7개를 확인했다. 장비 화면용 원작 2D Idle 프레임은 프로젝트에서 확인되지 않았다.
- 첫 오프라인 작업 목록 조회에서 ModDevGradle 2.0.149를 찾지 못했다. `.\gradlew.bat tasks --all --console=plain`과 `.\gradlew.bat build --console=plain` 성공 후 두 명령 모두 `--offline`으로 재확인했다. 빌드 작업 4개 UP-TO-DATE, test NO-SOURCE.
- 이번에는 게임을 실행하지 않았다. R01·R02는 사용자 검증 대기다. 새 월드에서 채집·설치, 세 줄 핫바 경계에서 휠 전환, 사망·부활과 저장 후 재접속을 우선 확인하는 것을 제안한다. R01 승인 후 R03 실제 장비 슬롯을 검증하고 원작 Idle을 연결하는 순서는 제안 단계다.

## R03-A 시안 방향 · 2026-12-13

- 사용자 결정에 따라 R03-A 시안 중앙에는 현재 브라우니 V2 대기 모션을 사용한다. 원작 SD Idle은 시안의 선행 조건에서 제외했다. 최종 화면 계획은 유지했다.
- `SPEC_V0.1.md`와 `prompts/R03_equipment.md`에 범위를 구분했다. PowerShell의 `ConvertFrom-Json`으로 비무장·장비 착용 대기 동작이 모두 3초 반복임을 확인했다. 시안에 사용할 장비 상태는 미정이다. 문서만 갱신했으며 빌드와 게임 실행은 하지 않았다.

## R03-A 장비 화면 시안 · 2026-12-13

- **사용자 검증 대기.** 사용자가 시안과 최종 장비 화면 모두 V2 비무장 Idle로 확정했다. 이전 원작 SD 계획은 폐기했다. `AGENTS.md`, `SPEC_V0.1.md`, `README.md`, `prompts/R03_equipment.md`, `prompts/R11_release.md`, `ALL_PROMPTS.md`에 반영했다.
- [HTML](docs/R03-A/Brownie_R03-A.html) · [3초 반복](docs/R03-A/Brownie_R03-A_idle.png) · [정지 화면](docs/R03-A/Brownie_R03-A.png) · [조작 및 재생성 안내](docs/R03-A/README.md). `docs/R03-A/source/`에 시안과 검사 도구를 두었다. 게임용 V2에서 비무장 몸체 142큐브·31본과 기존 텍스처를 읽어 `animation.brownie.idle` 9개 본 트랙을 사용했다. 시안용 카메라와 조명을 사용한다.
- `node docs/R03-A/source/build.mjs`, `node docs/R03-A/source/check.mjs --animate` 통과. 854×480, 1280×720, 1366×768, 1024×768 화면 안에 배치됨을 확인했다. 1600×900 캡처를 검토하고 각반 연결선을 조정했다. 0초와 3초 프레임 일치, 중간 동작 변화, 모델 회전·정면 복귀·일시정지·재생, 방어구 선택 강조, 4/27/9/4칸 검사를 통과했다. 반복 PNG 48프레임, 총 3초 확인.
- `.\gradlew.bat tasks --all --offline --console=plain`, `.\gradlew.bat build --offline --console=plain`, `py -B models/brownie/blocky_v2/check.py` 성공. 빌드 4개 UP-TO-DATE, test NO-SOURCE. 모드 코드·기존 자산 변경 없음. 게임은 실행하지 않았다.
- 방어구와 아이템 아이콘 및 수치는 `source/placeholder/slots.placeholder.js`의 예시다. 배치와 강조색은 검토안이다. 실제 장착·제작·인벤토리 연동과 저장·재접속 검증은 미착수다.

## R03-A 방어구 전용 배치 · 2026-12-13

- **사용자 검증 대기.** [시안](docs/R03-A/Brownie_R03-A.html)에서 소지품·핫바·보조 손·제작 영역을 뺐다. 중앙의 V2 비무장 모델을 기준으로 왼쪽 위부터 투구와 흉갑, 오른쪽 위부터 각반과 부츠를 표시한다. 기존 시안은 `backups/R03-A_before_armor_only.zip`에 보관했다.
- `docs/R03-A/source/`의 배치·슬롯·연결선·반복 캡처 영역·검사를 수정하고 HTML과 정지·반복 PNG를 재생성했다. 시안 README와 `SPEC_V0.1.md`, `prompts/R03_equipment.md`, `ALL_PROMPTS.md`를 갱신했다.
- `node docs/R03-A/source/build.mjs`, `node docs/R03-A/source/check.mjs --animate` 성공. 4개 해상도에서 좌우 정렬 및 중앙 배치, 방어구 4칸 순서, 다른 슬롯 제외, 4개 연결선 선택, 회전·정면 복귀와 재생 제어를 확인했다. 반복 PNG 48프레임 총 3초 확인.
- `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat build --offline --console=plain` 성공. 4개 작업 UP-TO-DATE, test NO-SOURCE. 게임 코드·기존 HUD·세이브는 변경하지 않았다. 장착 연동과 인게임 검증은 미실시다.

## R03-A 인벤토리 키로 두 화면 전환 · 2026-12-13

- **사용자 검증 대기.** [실행 HTML](docs/R03-A/Brownie_R03-A.html) · [전환 예시](docs/R03-A/Brownie_R03-A_cycle.png) · [소지품](docs/R03-A/Brownie_R03-A_inventory.png). 인벤토리 키를 한 번 누르면 V2 비무장 모델과 좌우 방어구 4칸이 표시되고, 두 번째 누르면 소지품 27칸과 핫바 9칸, 보조 손, 2×2 제작 및 결과 칸이 표시된다. 세 번째 E로 닫기, Esc로 즉시 닫기와 탭 선택은 시안의 잠정 동작이다.
- `docs/R03-A/source/`의 pages.js·pages.css, HTML 템플릿, 렌더링과 슬롯 예시, 생성·검사·반복 캡처 도구를 추가 또는 수정했다. 같은 폴더의 상위 README, `SPEC_V0.1.md`, `prompts/R03_equipment.md`, `ALL_PROMPTS.md`에 반영했다. 이전 파일은 `backups/R03-A_before_two_screens.zip`에 보관했다.
- `node docs/R03-A/source/build.mjs`, `node docs/R03-A/source/check.mjs --animate` 성공. E 순서·반복 입력 무시·한글 키 이벤트·Esc·다시 열기·탭 전환·핫바 선택과 기존 모델 동작, 4개 해상도의 두 화면 배치를 확인했다. 전환 PNG 50프레임 8초와 정지 화면 일치 확인.
- `.\gradlew.bat tasks --all --offline --console=plain`, `.\gradlew.bat build --offline --console=plain` 성공. 4개 작업 UP-TO-DATE, test NO-SOURCE. 시작 배경은 기존 월드 캡처, 아이콘과 수치는 예시다. 게임 키 설정과 실제 슬롯 연동·이동·제작·저장은 미구현이며 게임을 실행하지 않았다.

## R02 픽셀 HUD와 R03 게임 연동 · 2026-12-13

**사용자 검증 대기.** 시안의 두 화면을 게임에 적용했다. [1280×720 HUD](docs/R03/hud.png) · [장착 전](docs/R03/gear_empty.png) · [장착 후](docs/R03/gear.png) · [제작](docs/R03/items.png). 854×480에서도 [HUD](docs/R03/small_hud.png) · [장비](docs/R03/small_gear.png) · [소지품](docs/R03/small_items.png)을 캡처했다.

### 변경 내용

- `src/main/java/dev/lastorigin/brownie/client/`의 `BrownieHud.java`와 `PixelUi.java`에서 기존 HUD의 정렬·크기 조절·핫바 묶음을 유지하고 픽셀 테두리, 게임 글꼴, 기본 방어력·허기 아이콘을 적용했다. `java models/brownie/blocky_v2/PixelPortrait.java`로 기존 V2 초상화에서 `textures/gui/portrait_pixel.png`(48×52)를 만들었다. 원본 모델, 텍스처와 기존 HUD 이미지도 보존했다.
- `BrownieClient.java`에서 브라우니 상태일 때 기본 인벤토리 열기를 연결했다. `BrownieInventoryScreen.java`가 플레이어의 실제 `InventoryMenu`를 그대로 사용한다. 화면에 따라 보이는 칸과 클릭 영역만 바꾸고 서버의 슬롯 번호와 좌표는 변경하지 않는다. 상단 탭은 손에 아이템을 집은 상태에서도 작동한다. 숫자키는 실제 인벤토리의 핫바 교환을 따른다.
- `BrownieModel.java`에서 장비 화면만 V2 비무장 Idle을 3초 주기로 재생한다. 양손 아이템과 장비 상태를 바꾸지 않는다. 좌측에 투구·흉갑, 우측에 각반·부츠를 두고 방어력과 내구도를 표시한다. 모델을 드래그해 회전하고 정면 복귀·일시정지할 수 있다.
- 기본 E로 장비 → 소지품 → 닫기 순서로 전환한다. Esc는 즉시 닫기다. 두 번째 화면에서 커서와 제작 칸을 비우면 아래 버튼으로 기본 인벤토리와 제작법 책 또는 크리에이티브 목록을 열 수 있다. `lang/ko_kr.json`, `lang/en_us.json`, README, 기획서, R02·R03 프롬프트와 통합본도 갱신했다.
- [NeoForge 1.21.1 화면](https://docs.neoforged.net/docs/1.21.1/gui/screens/)과 [메뉴](https://docs.neoforged.net/docs/1.21.1/gui/menus/) 문서 및 로컬 21.1.265 소스의 슬롯·입력 처리를 확인했다. 버전, 의존성, 다음 단계는 변경하지 않았다. 변경 전 백업(로컬 전용 `backups/R03_before_pixel_ui.zip`)을 만들었고 커밋하지 않았다.

### 실행과 결과

- `.\gradlew.bat tasks --all --offline --console=plain`으로 작업 확인. 초기 오프라인 실행의 누락된 캐시와 게임 자산은 `.\gradlew.bat downloadAssets --console=plain`, 기존 런처 자산의 해시 대조와 온라인 실행으로 보완했다. 임시 검사용 코드의 Difficulty 참조 오류를 수정했다.
- 임시 전용 게임 폴더에서 `.\gradlew.bat -I "$qa/init.gradle" runClient --offline --console=plain` 실행. `$qa`는 임시 폴더 아래 `brownie_R03_pixel_1`이다. 각 실행마다 새 싱글플레이 평지 월드를 만들었다. [최종 검사 22개 통과](docs/R03/checks.txt). 기존 월드는 열지 않았다.
- 실제 인벤토리 객체 일치, 키 반복 무시, 탭 사이 투구 이동, 방어력 13 → 15, 빠른 해제와 재장착, 원목 1개로 판자 4개 제작, 막대기 12개를 6개씩 드래그 분할하고 제작 칸과 커서에 남긴 채 Esc로 닫아 12개 회수를 확인했다. 기본 화면 진입, 크리에이티브 목록, I로 재지정한 인벤토리 키, B로 비활성화한 경우를 확인했다.
- 확장 검사에서 재접속 후 9번 슬롯이 비어 있어야 한다는 가정 때문에 한 번 실패했다. 저장 데이터에서 반환된 막대기 12개를 확인했다. 해당 칸의 막대기와 아이템별 총량을 확인하도록 고쳐 새 월드에서 다시 실행했다. 재접속 후 투구, 방어력 15, 원목 8개, 판자 36개, 막대기 12개를 확인했다.
- `py -B models/brownie/blocky_v2/check.py` 통과. 임시 검사 경로 없이 `.\gradlew.bat build --offline --console=plain` 성공. Gradle test는 NO-SOURCE다. `build/libs/lao_t2_brownie-0.1.0-r00.jar`의 CRC 정상, 검사 클래스 미포함, 리소스 10개 원본 일치 및 한영 키 28개 일치 확인.
- **사용자 확인 필요.** 실제 키보드와 마우스의 Shift+클릭 조합은 직접 누르지 않고 동일한 QUICK_MOVE 동작을 검사했다. 조작감, 평소 쓰는 GUI 배율에서의 가독성, 다른 인벤토리 모드와의 호환성 및 멀티플레이는 미확인이다. 프로젝트에서 `.\gradlew.bat runClient`로 새 월드를 열어 확인한다. 오류 로그는 `run/logs/latest.log`다.

## R02·R03 사용자 인게임 확정 · 2026-12-13

- **완료.** 사용자가 직접 게임에서 확인하고 현재 픽셀 HUD와 장비·소지품 인벤토리를 그대로 확정했다. 이후 작업의 기준으로 삼는다. 기존 검사에서 다루지 않은 멀티플레이 및 다른 모드와의 호환성은 별도다.
- `.\gradlew.bat tasks --all --offline --console=plain`과 `.\gradlew.bat runClient --offline --console=plain` 성공. `run/logs/latest.log`에서 월드 저장과 정상 종료를 확인했다. 이번 확정 기록은 `PROGRESS.md`에만 반영했다.
- R04의 전용 아이템 보유 방식은 미정이다. 고정 보유 여부와 핫바 배치, 사망 시 처리 방침을 구분해 검토한다. R01의 남은 검증 및 R04 상태는 변경하지 않았다.

## R01·R04 요청 부분 · 귀속 장비 및 동작 · 2026-12-13

**사용자 검증 대기.** 사용자가 전용 아이템 귀속과 V2 직선형 외형, 기본 채굴 및 도구 동작, 한쪽 무릎 자세를 요청했다. [인게임 캡처 비교](docs/BoundV2/index.html) · [무릎 자세](docs/BoundV2/side.png) · [곡괭이](docs/BoundV2/tool3.png) · [1인칭](docs/BoundV2/held.png) · 변경 전 백업(로컬 전용 `backups/before_bound_pose_v2.zip`)

### 적용 범위

- `src/main/java/dev/lastorigin/brownie/`의 T2Brownie, BoundEquipment, BrownieShot에서 서버가 플레이어별로 전용 아이템 한 개를 별도 저장한다. 일반 슬롯과 드롭 목록에는 넣지 않는다. 사망 시 소유권을 복사하고 꺼낸 상태는 초기화한다. 기본 V 전환은 임시 선택이며 키 설정에서 변경할 수 있다. 기존 테스트 카드는 개발판 호환을 위해 유지했다.
- `client/BrownieClient.java`와 `BrownieModel.java`에서 기본 플레이어의 팔·몸통 동작을 V2에 연결했다. 한쪽 무릎 자세는 4틱 동안 전환한다. 기존 게임 동작 중에도 무릎 자세를 사용한다. 엎드림이 우선한다. 이동 속도·카메라 높이·충돌 크기는 그대로다. 확정한 HUD·인벤토리·비무장 Idle·캐릭터 텍스처는 백업과 바이트 단위로 일치한다.
- [변형 모델과 제작 도구](models/brownie/bound_v2/)에 편집용 두 모델과 생성·검사 스크립트를 보관했다. `src/main/resources/assets/`의 게임 geometry, 추가 동작 파일, 아이템 모델, 텍스처 아틀라스 항목 및 한영 문구를 반영했다. V2 원본을 보존했다. README 및 SPEC에 조작과 사용자가 정한 기준을 반영했다.
- [NeoForge 1.21.1 데이터 저장](https://docs.neoforged.net/docs/1.21.1/datastorage/attachments/) 및 로컬 병합 소스의 AttachmentType, PayloadRegistrar, PlayerRenderer, HumanoidModel과 입력 처리를 대조했다. 버전과 의존성은 유지했다. 다른 단계는 시작하지 않았다.

### 검증

- `.\gradlew.bat tasks --all --offline --console=plain` 확인 후 격리된 임시 폴더에서 `.\gradlew.bat -I "$qa/init.gradle" runClient --offline --console=plain` 실행. `$qa`는 임시 폴더의 `brownie_bound_v2`다. 매 실행마다 새 서바이벌 평지 월드를 사용했다. 최초 실행에서 아이템 아틀라스 누락 경고와 촬영용 카메라 방향을 수정했다. 부활 후 전환 검사 한 번 실패. 화면 준비 후 검사하도록 변경하고 대기 시간을 늘렸으며 이후 3회 통과했다. 최초 실패 원인은 단정하지 않는다.
- [최종 검사 21개](docs/BoundV2/checks.txt) 통과. Shift, V, Q·F의 가려진 도구 보호, 핫바 복귀, B 전환, 장비·소지품, 일반 사망과 부활, 저장 후 재접속, 실제 돌 채굴과 곡괭이 내구도 변화, 우클릭 시 전용 장비를 넣고 삽으로 길 만들기를 확인했다. 캐릭터 동작은 별도 시점으로 찍은 인게임 캡처로도 검토했다. 비교 페이지의 장면·프레임·재생 제어와 로컬 경로는 Node로 점검했다.
- `py -B models/brownie/bound_v2/build.py --check`, `py -B models/brownie/bound_v2/check.py`, `py -B models/brownie/blocky_v2/check.py` 통과. 전환 마지막 뒷발 접지 오차를 수정한 뒤 33개 지점과 세 자세의 하체 일치를 확인했다. 테스트 코드 없이 `.\gradlew.bat build --offline --console=plain` 성공. Gradle test는 NO-SOURCE. JAR의 CRC, 리소스 일치, 한영 키 33개, 검사 클래스 제외 확인.
- 사용자 확인은 프로젝트에서 `.\gradlew.bat runClient` 실행 후 새 월드에서 F5와 Shift, V를 사용한다. 오류 로그는 `run/logs/latest.log`다. 실제 조작감, 경사·계단에서의 접지, 왼손 설정과 모든 도구 종류, 멀티플레이는 검증하지 않았다. 지형별 발 위치 보정과 별도 무릎 이동 주기는 구현 범위에 포함하지 않았다. R04 전체 완료 또는 후속 단계 승인은 보류한다.

## R01 채굴·웅크리기 사용자 인게임 확정 · 2026-12-13

- **완료.** 사용자가 직접 확인한 현재 채굴 모션과 Shift 한쪽 무릎 자세를 이후 작업의 기준으로 확정했다. 다른 도구 사용, 귀속 장비 및 R04 전체 승인과 구분한다.
- 직전 `.\gradlew.bat runClient --offline --console=plain` 정상 종료와 `run/logs/latest.log`의 월드 저장을 확인했다. 이번에는 진행 기록만 변경했으며 게임 코드·모델·모션은 그대로 유지했다. 다음 단계는 미착수다.

## R01 기본 모션 · 2026-12-16

- **완료.** 2026-12-16 사용자가 현재 기본 모션 7종을 확정했다. 이후 작업은 이 버전을 기준으로 한다. [게임 화면 연속 재생](docs/BasicMotion/index.html)에서 각 동작을 고르고 속도와 프레임을 바꿀 수 있다.
- F5로 3인칭을 선택한다. Shift를 누르고 이동하면 몸을 낮추고 짧게 걷는다. 멈추면 기존 한쪽 무릎 자세로 돌아간다. Z로 엎드리기를 전환한다. 무릎을 접고 몸을 낮춘 뒤 팔과 다리를 교대로 움직인다. 빈손과 귀속 장비를 꺼낸 상태에서 모두 사용할 수 있다.
- Z는 로컬 플레이어의 3인칭 동작을 바꾼다. 1인칭 시점, 이동 속도와 충돌 범위는 유지했다. 지상의 자동 포복에도 같은 동작을 연결했다. 물에서는 기존 수영 동작을 사용한다.
- 점프 상승과 낙하를 구분하고 착지 충격에 따라 무릎을 굽힌다. 음식과 음료를 든 손을 입으로 가져간다. 피격 시 상체가 흔들리며 사망 시 무릎이 접히고 옆으로 쓰러진다.
- BrownieMotion.java에 움직임 상태와 관절 계산을 추가했다. BrownieClient.java와 BrownieModel.java에서 게임 속 모델에 적용했다. 장비 화면의 비무장 대기 동작, HUD와 채굴 동작은 유지했다. 수정 전 파일은 backups/before_motion_1216.zip에 보관했다.

### 검증

- 격리된 NeoForge 21.1.265 클라이언트의 새 평지 서바이벌 월드에서 [검사 11개](docs/BasicMotion/checks.txt)를 통과했다. 점프와 착지, 웅크림과 이동, 포복 이동, 장비 선택 유지, 빵과 우유 소비, 피격, 사망과 부활, 장비 화면 진입을 확인했다. 첫 촬영 후 엎드리기 전환에서 무릎이 먼저 접히도록 보정했다.
- V2 모델 검사 두 건과 일반 Gradle 빌드가 통과했다. Gradle test는 NO-SOURCE다. 최종 JAR의 리소스, 한영 키, CRC와 임시 검사 클래스 제외 여부를 확인했다.
- 경사·계단, 한 칸 높이 통로의 자동 포복, 수영 전환, 왼손 설정, 멀티플레이는 이번 실행에서 확인하지 않았다. 지형에 따라 발 위치를 조절하는 기능은 포함하지 않았다.
