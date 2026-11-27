# MSTarkovAirdrop

MSTarkov 서버에서 쓰는 공중 보급 연출 모드입니다. NeoForge 1.21.1, 클라이언트 전용.

수송기, 낙하산 달린 보급 상자, 연기 같은 연출만 담당합니다.
언제 어디에 떨어뜨릴지, 상자에 뭐가 들어가는지는 서버 플러그인 쪽에서 처리하고
서버가 `ms_airdrop:event` 채널로 신호를 보내면 클라에서 그대로 재생합니다.

## 빌드

```
./gradlew build
```

`build/libs` 에 jar 가 나옵니다. 클라이언트 mods 폴더에만 넣으면 됩니다.

## 출처

- [Airdrop: Supply Drops](https://github.com/FrostLeafKEE/Airdrop-Supply-Drops) (FrostLeafKEE, LGPL-3.0) - 수송기, 연출, 사운드
- [TaCZ Airdrops](https://github.com/Nova-Committee/TaCZ-Airdrops) (Nova Committee, MIT) - 보급 상자, 낙하산 모델

뭘 가져왔고 뭘 바꿨는지는 NOTICE.md 에 적어뒀습니다.

## 라이선스

LGPL-3.0
