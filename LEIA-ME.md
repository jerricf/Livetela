# LiveTela 0.1 (Android) - não compilado nem testado
1. Abra a pasta no Android Studio (JDK 17) e rode num aparelho Android 10+.
2. Várias plataformas: num servidor com Docker, preencha relay/.env, troque o segredo em mediamtx.yml e rode `docker compose up -d`.
   No app use rtmp://IP_DO_SERVIDOR:1935/live_SEU_SEGREDO
3. Só YouTube, sem servidor: rtmp://a.rtmp.youtube.com/live2/SUA_CHAVE
