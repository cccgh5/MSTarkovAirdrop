# NOTICE

이 모드는 LGPL-3.0-only 로 배포합니다. (LICENSE)

아래 두 프로젝트를 가져와서 수정한 것입니다.

## Airdrop: Supply Drops

- https://github.com/FrostLeafKEE/Airdrop-Supply-Drops
- FrostLeafKEE, LGPL-3.0-only

가져온 것
- 수송기 모델(AircraftAppearance)과 렌더링
- 비행/낙하 타이밍, 조명탄, 연기 파티클, 낙하산 줄 처리
- 수송기 텍스처(aircraft_*.png), 사운드(*.ogg, 엔진 소리 제외)
- 기본 보급 상자, 식량 상자 모델과 텍스처(airdrop_crate*.json, crate_*.png)
- 기본 낙하산 모델, 텍스처, rig(parachute_canopy.json, canopy_*.png, rigging.json)

## TaCZ Airdrops

- https://github.com/Nova-Committee/TaCZ-Airdrops
- Copyright (c) 2026 Nova Committee, MIT (licenses/TaCZ-Airdrops-MIT.txt)

가져온 것
- 보급 상자 모델, 텍스처
- 낙하산 모델, 텍스처, rig

## 수정한 부분 (2026-11-27)

- Forge 에서 NeoForge 1.21.1 로 옮기고 패키지와 네임스페이스를 ms_airdrop 으로 변경
- 수송기와 낙하 상자를 서버 엔티티로 만들지 않고, 서버가 보낸 메시지를 받아 클라에서 직접 그림
- 조명탄, 연기, 사운드도 전부 클라에서 재생
- 수송기 엔진 소리(aircraft_engine.ogg)는 다른 파일로 교체
- 상자 블록과 GUI, 신호탄 아이템, 전리품 테이블, 자동 투하 타이머, 데이터팩 설정은 뺌
