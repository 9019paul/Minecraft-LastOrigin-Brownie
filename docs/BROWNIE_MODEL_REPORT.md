# R01-A/B 모델 제작 현황

## 사용자 제공 본체 편집본 · 2026-12-11

**현재 검토 대상은 [브라우니 본체](../models/brownie/brownie.bbmodel)입니다.** [정면·측면·후면·45도 비교](../models/brownie/previews/four_views.png)에서 전용 텍스처를 적용한 모델을 확인할 수 있습니다.

| 항목 | 기존 자산과 이번 변경 |
|---|---|
| 바탕 모델 | 사용자가 제공한 `T2_Brownie_R01_Blockbench.zip`에 89큐브·27본의 캐릭터와 256×256 텍스처가 들어 있었습니다. 얼굴, 머리카락, 고글, 헤드셋, 후드, 재킷, 파우치, 부츠가 이미 구현되어 있었습니다. |
| 외형 | 앞머리 세 가닥의 끝 높이와 기울기를 조정했습니다. 머리카락 면에는 픽셀 단위의 가닥 명암을 보강하고, 갈색 홍채 아래쪽을 밝히고, 양 볼과 입꼬리를 수정했습니다. 제공 PNG와 비교해 RGB가 달라진 픽셀은 565개이며 알파 채널은 같습니다. |
| 관절 | 좌우 손·발 본을 추가해 총 31본입니다. 발끝·밑창은 발, 손은 손목 아래에서 움직이며 오른손 부착점은 손 본의 자식입니다. 부츠 안에서 겹치는 정강이의 하단 길이를 조절했습니다. 기존 89개 큐브의 식별자를 보존했습니다. |
| UV | 공막·홍채·반사점 7개 파츠의 앞면은 유지했습니다. 두께 방향과 뒷면 35곳의 면적 0 UV에는 각각 1픽셀 투명 타일을 할당했습니다. |
| 파일 | [편집본](../models/brownie/brownie.bbmodel), [전용 텍스처](../models/brownie/brownie.png), [Geometry 교환 파일](../models/brownie/brownie.geo.json). 별도 [무기 폴더](../models/brownie/weapon/)에는 사용자가 제공한 파일 3개가 그대로 들어 있습니다. |

### 확인 방법과 결과

1. Blockbench 5.2.4에서 작업본을 열어 얼굴·머리·고글·옷·장비, 큐브 89개와 텍스처 연결을 확인했습니다. 최종 표정과 UV 수정 뒤 저장한 편집본의 본 계층, 회전, 피벗, 큐브, UV와 내장 PNG를 읽어 네 시점을 다시 렌더링했습니다. 이 PNG들은 모델 데이터에서 계산한 렌더입니다.
2. 최종 편집본과 Geometry의 부모·피벗·회전·큐브 좌표 및 534개 UV를 전수 대조했습니다. UV 타일은 모두 범위 안에 있고 서로 겹치지 않습니다. 편집본에 내장된 PNG와 외부 파일은 바이트 단위로 일치했습니다. 원본 ZIP의 SHA-256은 `1a92ea0a102098bd3af9ecf3b35ddb189dc09b5ebacd29c01ca56f8603ffd48a`입니다.
3. 프로젝트 루트에서 `.\gradlew.bat tasks --all --offline --console=plain`으로 작업 등록을 확인했습니다. `.\gradlew.bat build --offline --console=plain` 성공, 4개 UP-TO-DATE, 단위 테스트 NO-SOURCE입니다. 모델은 편집 자산 폴더에 있습니다. Minecraft에서의 렌더링과 관절의 애니메이션 간섭은 미검증입니다.

**사용자 확인**　Blockbench에서 본체를 열고 정면의 표정과 앞머리, 옆얼굴과 고글의 돌출 정도, 후드와 뒷머리의 간격을 확인해 주세요. 파일을 옮길 때는 bbmodel·PNG·geo.json을 같은 폴더에 두시면 됩니다. 게임 내 플레이어 적용과 애니메이션은 별도 단계입니다.

## 이전 작업 기록 · 검사용 골격

사용자 본체 ZIP을 받기 전에는 브라우니 외형 조사와 미야비 구조 분석, 편집용 골격을 제작했습니다. 아래는 당시 골격의 기록입니다.

## Blockbench에서 확인하는 방법

[검사용 프로젝트](../models/brownie/placeholder_rig/placeholder_joint_rig.bbmodel)를 Blockbench에서 여십시오. 화면의 청록색은 캐릭터 왼쪽, 주황색은 오른쪽, 노란색은 목과 앞 방향입니다. 편집기에 표시된 큐브는 관절 중심과 뼈의 길이를 보여주는 표식입니다. [검사용 텍스처](../models/brownie/placeholder_rig/placeholder_joint_rig.png)는 파일 안에도 포함되어 있습니다.

오른쪽 Outliner에서 `root → torso → arm_left → forearm_left`를 펼쳐 보십시오. 아래팔 그룹을 회전하면 손이 따라갑니다. 다리에서는 `root → leg_left → lower_leg_left` 아래에 발이 있습니다. 확인한 뒤 실행 취소하면 기본 자세로 돌아갑니다.

## 구조와 교체 방법

- 총 22개 본입니다. 머리·몸통, 팔·아래팔·손, 허벅지·종아리·발을 구분했습니다. 머리카락의 전후좌우, 눈, 머리 장비 및 몸통 장비에는 빈 부착 그룹이 있습니다. 목, 팔꿈치, 무릎 등에는 중심을 표시하는 큐브를 배치했습니다.
- 31개 표식 큐브가 64×64 텍스처를 사용합니다. 면당 단색 4×4픽셀 타일로 186면을 구분했습니다. 당초의 80~120큐브 및 256×256 제안은 캐릭터 외형용 수치입니다. 이 골격은 관절 검사 목적이라 외형 밀도를 견줄 수 없습니다.
- 미야비의 위팔/아래팔, 허벅지/종아리 구분을 참고했습니다. 여기에는 손과 발도 독립 본으로 두었습니다. 관절 높이는 편집자가 변경할 수 있는 모델 단위 초깃값입니다. 목 24, 어깨 23, 팔꿈치 18.5, 손목 14.5, 고관절 15, 무릎 8, 발목 1.4입니다. 캐릭터의 공식 치수나 게임 충돌 판정으로 사용한 값은 없습니다.
- 사용자 제작 외형을 연결할 때는 이 프로젝트의 사본을 만들고 큐브를 대응하는 그룹에 넣으십시오. 외형에 맞춰 피벗을 조절하고 관절 확인이 끝난 그룹부터 표식 큐브를 숨기거나 제거하십시오. 사용자 텍스처를 불러온 뒤 외형 큐브에 UV를 할당해야 합니다. 표식용 PNG를 바꾸는 것만으로는 신체나 복장이 생기지 않습니다.
- [Geometry JSON](../models/brownie/placeholder_rig/placeholder_joint_rig.geo.json)은 동일 구조를 담은 Bedrock Geometry 1.12.0 교환 파일입니다. R00의 Java/NeoForge 프로젝트에는 이 데이터의 렌더러가 없습니다. Blockbench 편집 및 교환 단계를 확인했으며, NeoForge 런타임 호환성은 미검증입니다. [Blockbench 형식 문서](https://www.blockbench.net/wiki/docs/bbmodel/) · [Geometry 1.12.0](https://learn.microsoft.com/en-us/minecraft/creator/reference/content/visualreference/geometry.v1.12.0?view=minecraft-bedrock-stable)

## 실제 검증

| 검사 | 결과 |
|---|---|
| Blockbench 5.2.4에서 편집 프로젝트 열기 | 색상 텍스처, 좌우 관절 표식, 31개 큐브와 Outliner의 그룹을 실제 화면에서 확인했습니다. |
| `py models/brownie/placeholder_rig/verify_rig.py` | 22본·31큐브·186면 통과. 부모 관계, 두 파일의 피벗 및 큐브 위치 대응, 내장/외부 PNG 일치, UV 경계·중복·불투명도, 양팔·양다리의 연결점과 회전 반경을 검사했습니다. Python 3와 Pillow가 필요합니다. |
| 실제 모델의 시점 비교 | 저장한 bbmodel의 큐브와 UV 타일을 읽어 만든 정면·측면·후면·45도 투시 이미지를 각각 열어 보았습니다. 정면에서 양쪽이 대칭이고 노란 방향 표식이 측면에서 앞으로 나오는 것을 확인했습니다. |
| R00 회귀 검사 | 등록 작업 확인 후 `.\gradlew.bat build --offline --console=plain` 성공. 빌드 대상 4개는 최신 상태였고 단위 테스트는 NO-SOURCE였습니다. 빌드 JAR의 CRC, 모드 클래스·메타데이터, 테스트 카드 모델과 두 언어 파일도 확인했습니다. |
| 사용자 확인 필요 | 브라우니 외형 식별성, 옷·머리의 관절 간섭과 인게임 동작은 평가할 모델이 없어 미검증입니다. 이번 작업에서는 게임을 실행하지 않았습니다. |

**검사용 골격 뷰**　[정면](../models/brownie/placeholder_rig/previews/front.png) · [측면](../models/brownie/placeholder_rig/previews/side.png) · [후면](../models/brownie/placeholder_rig/previews/back.png) · [45도](../models/brownie/placeholder_rig/previews/perspective.png)
