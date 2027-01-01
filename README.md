# Minecraft × 라스트오리진 | T-2 브라우니

마인크래프트 Java Edition에서 T-2 브라우니를 직접 조종하는 싱글플레이 중심의 NeoForge 모드입니다. 기본 생존과 제작 규칙을 유지하면서 플레이어 외형, 동작, HUD, 장비 화면과 전용 장비를 연결합니다.

[진행 기록](PROGRESS.md) · [V0.1 기획](SPEC_V0.1.md) · [장비 화면](docs/R03/gear.png) · [소지품 화면](docs/R03/items.png) · [편집용 모델](models/brownie/bound_v2/)

![현재 개발판의 픽셀 HUD와 브라우니](docs/R03/hud.png)

## 설치하기 · V0.1

| 필요한 것 | 버전 |
|---|---|
| Minecraft | **Java Edition 1.21.1** (베드락·모바일판에서는 쓸 수 없습니다) |
| NeoForge | **21.1.265** · [설치 프로그램](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-installer.jar) |
| Java | 21. 게임은 런처에 포함된 것을 쓰며, NeoForge 설치 프로그램을 실행할 때 필요합니다 |
| 다른 모드 | 필요 없습니다 |

1. 마인크래프트 런처에서 1.21.1을 한 번 실행했다가 끕니다.
2. NeoForge 설치 프로그램을 실행해 **Install client**를 선택합니다.
3. `lao_t2_brownie-0.1.0.jar`를 `%appdata%\.minecraft\mods` 폴더에 넣습니다. 폴더가 없으면 만듭니다. 이전 버전의 파일이 있으면 지웁니다.
4. 런처에서 `neoforge-21.1.265`를 골라 실행합니다. **Mods** 목록에 **T-2 Brownie 0.1.0**이 보이면 됩니다.
5. 처음에는 새 서바이벌 월드에서 시작하기를 권합니다. 쓰던 월드에 넣을 때는 먼저 월드 폴더를 백업합니다.

설치 파일은 [Releases](https://github.com/9019paul/Minecraft-LastOrigin-Brownie/releases)에서 받습니다. 아직 올라와 있지 않거나 직접 만들려면 아래의 빌드 방법을 따르며, 결과는 `build/libs/`에 생깁니다.

**제거하기.** 월드를 백업하고, **접어 둔 텐트를 모두 펴서** 안의 물건을 꺼낸 뒤 `mods` 폴더에서 JAR을 지웁니다. 접힌 텐트는 안에 든 물건까지 함께 사라집니다. 펴 둔 텐트의 천과 침낭, 길리슈트, 탄약, 전용 소총은 사라지고 상자·화로 같은 일반 시설과 그 안의 일반 물건은 남습니다.

**알아 둘 점**

- 싱글플레이를 기준으로 만들었습니다. 실제 멀티플레이와 다른 모드와의 조합은 확인하지 않았습니다.
- 탑승·관전·수면 중이거나 채팅을 입력하는 동안에는 기본 HUD가 나옵니다. 말이나 보트를 타거나 겉날개로 나는 동안에는 외형도 기본 모습으로 보입니다.
- 주로 쓰는 손을 왼손으로 바꿔도 소총은 오른쪽에 듭니다.
- 텐트를 편 직후 게임이 강제 종료되면 텐트가 둘로 남을 수 있습니다. **저장하고 나가기**로 끝내면 안전합니다.
- 비공식 팬 제작물입니다. 라스트오리진과 마인크래프트의 권리는 각 권리자에게 있습니다.

## 개발 현황 · 2027-01-01

| 단계 | 상태 | 적용 범위 |
|---|---|---|
| R00 | 완료 | 개발 환경, 빌드, 모드 등록과 테스트 카드 |
| R01 | 사용자 확정 | 직선형 V2 모델, 픽셀 텍스처, 1인칭 빈손과 전용 장비, 3인칭 동작. 이동·무장·사격 동작, 채굴과 도구 사용, 한쪽 무릎 자세와 기본 모션 7종. [조준과 사격 자세](docs/R01/fixes_before_after.png) |
| R02·R03 | 인게임 확정 | 픽셀 HUD, 방어구 4칸과 비무장 대기 모델, 소지품·핫바·보조 손·제작 화면 |
| R04 | 사용자 확정 | 귀속 소총의 보유·전환·저장, 사격, 장탄 30발과 탄약 소비, 재장전. 정비는 R10 범위입니다. |
| R05 | 완료 | [탄약 HUD](docs/R05/hud.png), 탄약 제작법, 소총 내구도 |
| R06 | 사용자 확정 | [길리 후드와 도롱이](docs/R06/worn.png), 덩굴 제작법, 적대 몹 감지 거리 감소 |
| R07 | 사용자 확정 | [군용 침낭](docs/R07/sleep.png), 부활 지점, 브라우니가 자는 모습 |
| R08 | 사용자 확정 | [군용 텐트](docs/R08/tent.png)의 설치, 출입문, 회수 |
| R09-A | 사용자 확정 | [텐트 시설](docs/R09-A/layout.png) 여섯 가지를 한꺼번에 놓기, 갑옷 거치대에 건 길리슈트 |
| R09-B, R09-C | 사용자 확정 | [시설째 접기](docs/R09-B/pack.png)와 다시 펼 때 같은 배치로 놓기 |
| R09-D | 사용자 확정 | 상자와 화로의 물건, 거치대의 방어구까지 [함께 접기](docs/R09-D/content.png) |
| R09-E, R09-F | 사용자 확정 | [부활 지점 연동](docs/R09-F/camp.png)과 텐트 안정성 [검증](docs/R09-F/checks.txt) |
| R10 | 사용자 확정 | 텐트 작업대에서 [소총 정비](docs/R10/service.png) |
| R11 | 완료 | [처음부터 끝까지 이어서 플레이한 통합 시험](docs/R11/journey.png)과 V0.1 배포 파일 |

빌드에 표시되는 버전은 `0.1.0`이고 모드 ID는 `lao_t2_brownie`입니다. 단계별 완료 여부는 [진행 기록](PROGRESS.md) 상단에서 확인합니다.

## 다른 PC에서 빌드하고 실행하기

| 항목 | 버전 | 설정 위치 |
|---|---|---|
| JDK | 64비트 Java 21 | `build.gradle`의 Java 도구 모음 |
| Minecraft Java Edition / NeoForge | 1.21.1 / 21.1.265 | `gradle.properties` |
| Gradle / ModDevGradle | 9.2.1 / 2.0.149 | `gradle/wrapper/gradle-wrapper.properties`, `build.gradle` |

1. 저장소를 복제하고 JDK 21을 설치합니다. `JAVA_HOME`을 사용하는 경우 JDK 21 설치 폴더를 지정합니다. 첫 실행에는 Gradle과 게임 의존성을 내려받을 인터넷 연결이 필요합니다.
2. `gradlew.bat`가 있는 폴더에서 PowerShell을 열고 다음 명령을 한 줄씩 실행합니다. 두 버전 확인 결과가 모두 21인지 확인합니다.

```powershell
java -version
javac -version
.\gradlew.bat --version
.\gradlew.bat build
.\gradlew.bat runClient
```

3. 빌드 결과는 `build/libs/lao_t2_brownie-0.1.0.jar`입니다. 개발 클라이언트가 열리면 **Mods → T-2 Brownie**를 확인한 뒤 새 서바이벌 월드로 들어갑니다. 개발 인스턴스는 `run/`에 생성됩니다. 다른 PC의 월드와 개인 옵션은 복제되지 않습니다.
4. 실행 오류는 `run/logs/latest.log`와 `run/crash-reports/`에서 확인합니다. Gradle에 등록된 작업은 `.\gradlew.bat tasks --all`로 조회합니다.

저장소의 Wrapper를 사용하므로 전역 Gradle 설치, 별도 리소스 팩, 외부 참고용 모드 JAR은 필요하지 않습니다. macOS·Linux에서는 루트에서 `sh gradlew build`와 `sh gradlew runClient`를 사용합니다. 이번 복구 검사는 Windows에서 진행했습니다.

## 현재 개발판 확인 · 귀속 장비와 캐릭터 동작

프로젝트 폴더의 PowerShell에서 `.\gradlew.bat runClient`를 실행하고 새 서바이벌 월드에 들어갑니다. 브라우니가 기본으로 켜져 있습니다. B로 기본 화면과 비교할 수 있습니다.

- **V**로 귀속 장비를 꺼내거나 넣습니다. 설정의 T-2 브라우니 항목에서 변경할 수 있습니다. 평소 쓰는 핫바 칸을 선택한 상태에서 확인하세요. 이전 테스트 카드는 호환을 위해 선택 중 전용 장비를 계속 표시합니다.
- 귀속 장비는 플레이어 데이터에 한 개만 보관됩니다. 인벤토리에는 별도 칸이 없습니다. 다른 핫바 칸 선택, 우클릭으로 일반 아이템 사용, B로 전환하면 귀속 장비를 넣습니다. 꺼낸 동안 Q와 F로 가려진 도구를 버리거나 교환하지 않습니다. 사망·재접속 뒤에는 장비를 넣은 상태로 시작합니다.
- 소총을 꺼낸 동안 왼쪽 클릭으로 쏘고 **R**로 재장전합니다. 소지품의 **브라우니 소총 탄약** 1개가 1발입니다. 재장전에는 2초가 걸리고, 그 전에 소총을 넣거나 핫바 칸을 바꾸면 취소되며 탄약은 줄지 않습니다. 탄약은 구리 주괴 1개와 화약 1개로 [16발씩 제작](docs/R05/craft.png)하며 소지품의 2×2 칸에서도 됩니다. 시험할 때는 `/give @s lao_t2_brownie:rifle_ammo 64`를 사용합니다. [3인칭](docs/R04/reload_third_person.png) · [1인칭](docs/R04/reload_first_person.png)
- 소총을 꺼내면 핫바 위에 장탄 수, 예비 탄약, 총알 눈금과 내구도 막대가 [표시](docs/R05/states.png)됩니다. 소총은 한 발에 내구도 1을 쓰고 1,500발 뒤에는 피해가 절반이 됩니다. 사라지지는 않으며 텐트 안 작업대에서 정비할 수 있습니다.
- 작업대에서 덩굴 5개로 **길리 후드**, 8개로 **길리 도롱이**를 [만듭니다](docs/R06/craft.png). 배치는 투구, 흉갑과 같습니다. 덩굴은 가위로 캐야 나옵니다. 둘을 함께 입으면 적대 몹이 알아채는 거리가 절반이 되고, 웅크리면 40%가 됩니다. 이미 쫓아오는 몹과 맞은 몹은 속지 않습니다.
- 양털 3개(색 무관)와 가죽 3개로 **군용 침낭**을 [만듭니다](docs/R07/craft.png). 바닥에 우클릭으로 펴고, 밤에 다시 우클릭하면 [잡니다](docs/R07/sleep.png). 누우면 그 자리가 부활 지점이 됩니다. 침낭을 걷으면 부활 지점이 해제되고, 같은 자리에 다시 펴도 누워야 다시 등록됩니다. 네더와 엔드에서는 침대처럼 폭발합니다.
- 소총은 텐트 안 작업대에서 [정비합니다](docs/R10/service.png). **철 주괴를 들고 웅크린 채** 작업대를 우클릭하면 1개마다 내구도가 25% 회복됩니다. 그냥 우클릭하면 평소처럼 제작 화면이 열립니다. 텐트 밖의 작업대에서는 정비할 수 없습니다.
- 양털 4개(색 무관), 가죽 2개, 막대 2개로 **군용 텐트**를 [만듭니다](docs/R08/craft.png). 평평한 바닥에 우클릭하면 문이 플레이어 쪽을 향하도록 [펴집니다](docs/R08/tent.png). 바닥 6×6칸과 높이 3칸이 필요하고, 자리가 없으면 무엇이 막는지 알려줍니다. 앞면에 우클릭하면 문이 열리고 닫힙니다. 안에서는 문 옆의 당김끈이나 말아 올린 가림막에 우클릭하면 닫힙니다. 양손을 비우고 웅크린 채 앞면에 우클릭하면 접혀서 소지품으로 돌아옵니다. 안에 누가 있으면 접히지 않습니다. 천을 부수면 전체가 접혀 텐트 1개가 떨어집니다. 안쪽은 4×4칸의 어두운 방이라 횃불이나 랜턴이 필요합니다.
- 텐트 안에서 양손을 비우고 옆벽이나 뒷벽을 우클릭하면, 소지품에 있는 **랜턴, 군용 침낭, 상자, 작업대, 화로, 갑옷 거치대**가 [제자리에](docs/R09-A/layout.png) 한꺼번에 놓입니다. 없는 것은 나중에 같은 방법으로 더합니다.
- 텐트를 접으면 제자리에 있는 시설도 [함께 들어갑니다](docs/R09-B/pack.png). 다른 곳에 펴면 문 방향이 달라도 같은 배치로 놓입니다. 텐트 아이템에 마우스를 올리면 들어 있는 시설과 물건 수가 보입니다.
- 상자와 화로의 물건, 갑옷 거치대의 방어구도 [그대로 보존됩니다](docs/R09-D/content.png). 굽던 화로는 접으면 멈추고 펴면 이어서 굽습니다. 다른 텐트나 물건이 든 셜커 상자가 안에 있으면 접히지 않습니다. 물건이 든 텐트 아이템이 선인장이나 용암 등에 파괴되면 시설과 물건이 쏟아집니다.
- 텐트 안 침낭에서 자면 그곳에서 [부활합니다](docs/R09-F/camp.png). 텐트를 접으면 그 부활 지점이 해제되고, 다른 곳에 펴도 한 번 자야 새로 정해집니다. 다른 침대에 정한 부활 지점은 바뀌지 않습니다.
- 시설이 든 텐트는 접는 순간 바로 저장되므로 그 뒤에 게임이 강제 종료되어도 잃지 않습니다. 텐트를 편 뒤 자동 저장(약 5분) 전에 강제 종료되면 바닐라 상자와 마찬가지로 텐트가 둘로 남을 수 있습니다.
- **F5**로 3인칭을 선택하면 점프·낙하·착지, 식사·음료, 피격·사망 동작을 볼 수 있습니다. [인게임 모션 미리보기](docs/BasicMotion/index.html)에서 동작별로 재생할 수 있습니다.
- **Shift**로 멈춰 있을 때는 기존 한쪽 무릎 자세를 유지합니다. 이동 키를 함께 누르면 허리를 낮추고 걸으며, 멈추면 다시 한쪽 무릎을 댑니다.
- **Z**로 지상에서 엎드리기를 켜고 끕니다. 빈손으로도 전환할 수 있습니다. 엎드린 채 이동하면 낮은 포복이 적용됩니다. 한 칸 높이 통로에서 게임이 자동으로 포복 자세를 취할 때도 같은 동작을 사용합니다. 물에서는 수영 동작을 유지합니다.
- Z는 3인칭 애니메이션용입니다. 실제 충돌 크기와 카메라 높이, 이동 속도, 통과 가능한 공간은 기존 게임 규칙을 따릅니다.
- 인벤토리 키(기본 E)를 누를 때마다 [장비](docs/R03/gear.png) → [소지품](docs/R03/items.png) → [게임 화면](docs/R03/hud.png) 순으로 전환합니다. Esc로 어느 쪽에서든 닫을 수 있습니다.
- 소지품에서 방어구를 집고 상단 장비 탭을 클릭한 뒤 해당 부위에 놓습니다. 중앙 모델을 드래그하면 회전합니다. 정면 복귀와 일시정지는 미리보기에만 적용됩니다.
- 제작법 책이나 크리에이티브 목록은 커서와 2×2 제작 칸을 비운 뒤 소지품 왼쪽 아래 버튼으로 엽니다.
- 오류 로그는 `run/logs/latest.log`에 있습니다. [진행 기록](PROGRESS.md)에 검증 범위와 보류 항목을 정리했습니다.

## 개발 파일과 보관 기준

| 위치 | 용도 |
|---|---|
| [Java 소스](src/main/java/dev/lastorigin/brownie/) | 아이템·귀속 데이터·사격 처리와 `client/`의 렌더링, 입력, 동작, HUD, 인벤토리 |
| [게임 리소스](src/main/resources/) | 모드 메타데이터, Geometry, 텍스처, 애니메이션 JSON, 아이템 모델, 한국어·영어 번역 |
| [모델 작업 폴더](models/brownie/) | Blockbench 편집본, PNG, 교환용 JSON, 이전 단계 모델, 렌더와 검사 도구. `blocky_v2/`는 확정 원형이고 `bound_v2/`는 귀속 장비와 무릎 자세가 반영된 편집본입니다. |
| [개발 문서](docs/) | 제작 보고서, UI 시안, 인게임 캡처와 검사 결과. HTML은 복제 후 같은 폴더 구조에서 브라우저로 엽니다. |
| [단계별 작업 지침](prompts/) | 기획과 검증 기준. 구현 상태는 `PROGRESS.md`에서 확인합니다. |
| 루트와 [Wrapper](gradle/wrapper/) | Gradle 설정·실행 스크립트, Wrapper JAR과 배포본 체크섬, 기획·진행 문서, 템플릿 라이선스 |

### 선택 사항 · 게임 내 자동 검사

`src/gametest/`에 사격·탄약·길리슈트·침낭·텐트·작업대 검사 76개가 있습니다. 화면 없이 임시 서버를 띄워 실행하고 결과를 출력합니다. 임시 월드는 `build/gametest/`에 만들어지고, 검사 코드는 모드 JAR에 들어가지 않습니다.

```powershell
.\gradlew.bat runGameTestServer
```

### 선택 사항 · 모델 검사

게임 실행에는 Python이 필요하지 않습니다. Python이 설치된 Windows에서는 아래 명령으로 현재 V2 파생 자산과 관절을 확인할 수 있습니다. 생성 스크립트의 `--check` 옵션을 유지합니다.

```powershell
py -B models/brownie/bound_v2/build.py --check
py -B models/brownie/bound_v2/check.py
py -B models/brownie/ghillie/build.py --check
```

이전 `blocky_v2/check.py`는 마지막에 로컬 리소스 팩 ZIP도 검사합니다. 이 검사가 필요하면 **별도 임시 폴더에 복사한** `models/brownie/`에서 `py -B blocky_v2/shape.py` 실행 후 `py -B blocky_v2/check.py`를 실행합니다. `shape.py`는 편집본을 다시 쓰므로 작업 원본에서는 실행하지 않습니다.

### 비공개 저장소 관리

- [.gitignore](.gitignore)는 검토한 루트 파일과 소스·자산 형식을 선별합니다. 새 폴더나 형식이 보이지 않으면 `git check-ignore -v -- 경로`로 규칙을 확인합니다.
- `references/`, 외부 자료 분석 문서, 게시 초안, 백업, 압축본, `build/`, `.gradle/`, `run/`, 월드, 로그, 개인 설정과 키 파일은 로컬에 둡니다. JAR은 `gradle/wrapper/gradle-wrapper.jar`만 관리합니다.
- 프로젝트의 `gradle.properties`에는 공통 빌드 옵션과 버전만 둡니다. 계정별 값은 저장소 밖의 사용자 Gradle 설정에서 관리합니다. 허용된 경로에 넣은 이미지나 문서 내용도 커밋 전에 확인합니다.
- 첫 커밋 전에는 `git ls-files --others --exclude-standard`로 후보를 검토합니다. 이후에는 `git status --short`와 GitHub Desktop의 **Changes**를 확인합니다. 비공개로 게시할 때 **Keep this code private** 선택을 유지합니다.

---

<details>
<summary>초기 개발 키트와 R00 당시 사용법 및 호환성 조사 기록</summary>

아래는 개발 초기의 작업 순서와 조사 결과입니다. 현재 설치 및 실행에는 위의 개발판 절차를 사용합니다.

## 사용 순서 (Windows 기준)
1. ZIP을 풀어 새 모드 프로젝트 전용 폴더에 내부 파일과 prompts 폴더를 넣는다. 기존 프로젝트에 적용할 경우 기존 AGENTS.md 등이 있으면 덮어쓰지 말고 먼저 비교한다.
2. Codex 또는 Claude Code에서 해당 폴더를 열고, 처음에는 R00만 실행한다. 두 도구가 같은 파일을 동시에 수정하지 않도록 한다.
3. 아래 시작 문장을 채팅에 붙여넣는다.

> AGENTS.md, SPEC_V0.1.md, PROGRESS.md와 prompts/R00_environment.md를 읽고 R00만 실제로 구현해 주세요. 완료 기준을 검증하고 한국어로 보고한 뒤 멈춰 주세요. 다음 단계는 제가 인게임 확인 후 지시하겠습니다.

4. 빌드 성공 여부와 사용자가 실행한 인게임 테스트 결과를 확인한다. 정상 동작 시 다음 단계로 이동한다. 예: `prompts/R01_brownie_player.md`를 읽고 R01만 구현해 주세요.
5. 오류가 있으면 같은 단계에서 수정한다. 파일 백업 또는 Git 커밋은 사용자 확인 후 진행한다. `PROGRESS.md`에 결과를 기록한다.

## 파일 역할
- AGENTS.md: Codex 및 공통 작업 규칙. 정확한 이름은 복수형 AGENTS.md이다.
- CLAUDE.md: Claude Code가 공통 지침을 참조하게 하는 파일.
- SPEC_V0.1.md: 지금까지 기획한 기능과 잠정안의 요약.
- PROGRESS.md: 실제 구현 및 테스트 상태 기록.
- prompts/: 각 개발 단계의 독립 실행 프롬프트. R09는 A~F로 분할.
- ALL_PROMPTS.md: 프롬프트를 한 문서에서 읽는 용도. 전체를 한 번에 실행시키지 않는다.

## 단계 목록
- R00: 개발 환경 구축 (`prompts/R00_environment.md`)
- R01: 브라우니 직접 플레이 (`prompts/R01_brownie_player.md`)
- R02: 기본 전술 HUD (`prompts/R02_hud.md`)
- R03: 장비 화면 및 V2 비무장 Idle (`prompts/R03_equipment.md`)
- R04: 브라우니 소총 기본 기능 (`prompts/R04_rifle.md`)
- R05: 탄약 보급·내구도·무기 HUD (`prompts/R05_ammo_hud.md`)
- R06: 길리슈트 (`prompts/R06_ghillie.md`)
- R07: 군용 침낭 (`prompts/R07_sleeping_bag.md`)
- R08: 군용 텐트 외형과 빈 공간 (`prompts/R08_tent_shell.md`)
- R09-A: 텐트 내부 시설 일괄 설치 (`prompts/R09-A_tent_install.md`)
- R09-B: 텐트와 시설 일괄 회수 (`prompts/R09-B_tent_pack.md`)
- R09-C: 등록된 시설 배치 보존 (`prompts/R09-C_tent_layout.md`)
- R09-D: 상자·화로 물품 보존 (`prompts/R09-D_tent_inventory.md`)
- R09-E: 침낭과 텐트 부활 지점 연동 (`prompts/R09-E_tent_respawn.md`)
- R09-F: 텐트 데이터 안정성 검증 (`prompts/R09-F_tent_validation.md`)
- R10: 야전 작업대 (`prompts/R10_field_workbench.md`)
- R11: V0.1 통합 테스트 및 빌드 (`prompts/R11_release.md`)

## 참고 문서
- Codex 공통 지침 및 작업 단위: https://developers.openai.com/cookbook/examples/codex/iterating-development-workflows-with-codex
- Claude Code: https://code.claude.com/docs/en/how-claude-code-works
- NeoForge 1.21.1 조합법: https://docs.neoforged.net/docs/1.21.1/resources/server/recipes/
- NeoForge 1.21.1 GUI 메뉴: https://docs.neoforged.net/docs/1.21.1/gui/menus/
- NeoForge 1.21.1 아이템 데이터: https://docs.neoforged.net/docs/1.21.1/items/datacomponents/
- NeoForge 1.21.1 테스트: https://docs.neoforged.net/docs/1.21.1/misc/gametest/

최초 개발 키트에는 기획 및 구현 지시 파일이 들어 있었다. R00에서 아래의 최소 모드와 테스트 카드를 추가했다.

## R00 개발 환경

| 항목 | 이 프로젝트에서 사용하는 버전 |
|---|---|
| 게임 | Minecraft Java Edition 1.21.1 |
| 모드 로더 | NeoForge 21.1.265 |
| 개발 JDK | Java 21, 이 PC에서 확인한 Oracle JDK 21.0.13.0.3+1-LTS-2 (64비트) |
| 빌드 도구 | Gradle Wrapper 9.2.1, ModDevGradle 2.0.149 |
| 모드 | 임시 표시명 `T-2 Brownie`, 버전 `0.1.0-r00`, 내부 ID 후보 `lao_t2_brownie` |

공식 1.21.1 MDK의 래퍼와 이 PC에 배포 파일이 캐시된 NeoForge 버전을 사용한다. 개발 클라이언트에 필요한 모드는 NeoForge와 이 프로젝트뿐이다. 내부 ID는 아이템 저장 키의 일부이므로 이후에도 유지한다. [NeoForge 시작 안내](https://docs.neoforged.net/docs/1.21.1/gettingstarted/) · [MDK 원본](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle/tree/6440947d1b46d8eab8a29258ab3be4d3bbf43caf) · [로더 배포본](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.265/)

### Windows에서 실행하기

1. 이 폴더에서 PowerShell을 연다. 다른 PC에서는 64비트 JDK 21을 설치하고 `java -version`과 `javac -version`이 모두 21인지 확인한다. 첫 실행에는 개발 도구와 게임 파일을 받기 위한 인터넷 연결이 필요하다.
2. 아래 명령을 한 줄씩 실행한다. `build`가 성공하면 `build\libs\lao_t2_brownie-0.1.0-r00.jar`가 생긴다. 개발용 클라이언트는 프로젝트의 `run\` 폴더를 사용한다.

   ```powershell
   .\gradlew.bat --version
   .\gradlew.bat tasks --all
   .\gradlew.bat build
   .\gradlew.bat runClient
   ```

3. 타이틀 화면의 **Mods**에서 **T-2 Brownie**와 버전 **0.1.0-r00**을 확인한다.
4. **싱글플레이 → 새 세계 만들기**에서 **크리에이티브**를 선택하고 명령어를 허용한다. 인벤토리의 검색 탭에서 한국어는 **브라우니 테스트 카드**, 영어는 **Brownie Test Card**를 검색한다. 재료 탭에서도 찾을 수 있다.
5. 채팅에서 `/give @s lao_t2_brownie:test_card 1`을 실행한다. 종이 아이콘의 카드 한 장이 들어오면 등록·지급이 정상이다. 새 월드의 결과를 확인한 뒤 게임 메뉴에서 저장하고 종료한다.

게임이 열리기 전의 빌드 오류는 PowerShell의 첫 번째 실패 작업과 `What went wrong`을 확인한다. 실행 중 오류는 `run\logs\latest.log`, 충돌 보고서가 생성되면 `run\crash-reports\`의 최신 파일을 확인한다.

### 후속 기능 호환성 조사

| 대상 | 확인한 근거와 남은 검증 |
|---|---|
| 플레이어 모델링 | Blockbench는 모델 제작에 쓸 수 있다. 실제 21.1.265 소스에 모델 레이어 등록용 `EntityRenderersEvent.RegisterLayerDefinitions`, 플레이어 본체 렌더링의 `RenderPlayerEvent.Pre`, 1인칭 팔의 `RenderArmEvent`가 있다. 브라우니의 뼈대, 양 시점 외형과 방어구 정렬은 자산이 생긴 뒤 검증한다. [Blockbench](https://blockbench.net/) · [NeoForge 소스 배포](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.265/) |
| 애니메이션 | playerAnimator `2.0.0+1.21.1-forge`의 배포 페이지가 NeoForge를 명시한다. 기본 플레이어 뼈대에 키프레임을 적용하는 후보이며, 커스텀 뼈대·1인칭 손과의 조합은 미검증이다. [개발자 설명](https://github.com/KosmX/minecraftPlayerAnimator/blob/1.21/README.md) · [버전별 배포 정보](https://modrinth.com/mod/playeranimator/version/YMsfZkrU) |
| 게임 내 총기 | 1.21.1은 아이템별 데이터 저장·동기화와 클라이언트→서버 입력 전달을 지원한다. 단일 소총은 해당 API로 구현할 수 있는 후보이고, 같은 버전용 총기 모드 배포 사례도 있다. R04 구현 방식과 외부 의존성 채택은 보류한다. [아이템 데이터](https://docs.neoforged.net/docs/1.21.1/items/datacomponents/) · [통신 API](https://docs.neoforged.net/docs/1.21.1/networking/payload/) · [1.21.1 NeoForge 총기 모드 배포 사례](https://modrinth.com/mod/vanilla-animated-guns/version/1.1.1-NeoForge-1.21.1) |

위 후보의 호환성 조사는 문서·배포 대상·API 확인까지다. R00에는 애니메이션·총기 모드나 브라우니 원작 자산을 포함하지 않는다. 테스트 카드의 전용 모델 파일 `src/main/resources/assets/lao_t2_brownie/models/item/test_card.json`은 게임에 들어 있는 종이 모델을 참조한다.

</details>
