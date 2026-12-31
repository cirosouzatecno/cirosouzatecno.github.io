# AdMob — Detalhes para Mediação Terceirizada

Use estes valores ao mapear os blocos de anúncios do app **Tigre da Sorte** na plataforma de mediação.

## Identificadores

| Campo | Valor |
|-------|-------|
| Nome do app | Tigre da Sorte |
| ID do app na AdMob | `ca-app-pub-8451606340225228~1296987255` |
| ID do bloco — Banner | `ca-app-pub-8451606340225228/2499076640` |
| ID do bloco — Abertura do app (App Open) | `ca-app-pub-8451606340225228/2883676294` |
| ID do bloco — Recompensado (Rewarded) | `ca-app-pub-8451606340225228/2313876836` |

## Como configurar na mediação

1. Faça login na sua conta na plataforma de mediação terceirizada.
2. Adicione o AdMob como rede de anúncios (source).
3. Insira o **ID do app na AdMob** acima.
4. Crie os blocos de anúncios na plataforma usando os IDs de unidade correspondentes (Banner e/ou Abertura do app).
5. Publique as alterações e aguarde a propagação.

## Notas de implementação no app

Os IDs estão centralizados em `app/src/main/java/com/example/ads/AdMobConfig.kt`:

- `AdMobConfig.APP_ID` → `AndroidManifest.xml` (`com.google.android.gms.ads.APPLICATION_ID`)
- `AdMobConfig.PROD_BANNER_AD_UNIT_ID` → usado em release builds (`AdMobBanner`)
- `AdMobConfig.PROD_APP_OPEN_AD_UNIT_ID` → usado em release builds (`AppOpenAdManager`)
- `AdMobConfig.PROD_REWARDED_AD_UNIT_ID` → usado no fluxo "Ganhar +50 créditos" (`RewardedAdManager`): o saldo só é creditado após o usuário assistir o anúncio até o final, via callback de recompensa do AdMob.
- Em debug builds, o app usa automaticamente os IDs de teste do Google para evitar tráfego inválido.

## Arquivo `app-ads.txt`

Já presente na raiz do repositório (`app-ads.txt`):

```
google.com, pub-8451606340225228, DIRECT, f08c47fec0942fa0
```

Ele deve ser publicado no mesmo domínio do site do app (ex: `cirosouzatecno.github.io/app-ads.txt`) para autorizar o vendedor no AdMob.
