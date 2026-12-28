-- HU-17: lista configurable de user agents internos/monitoreo excluidos de metricas.
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'internal_traffic_user_agents',
       'Googlebot,Bingbot,DuckDuckBot,YandexBot,AhrefsBot,SemrushBot,MJ12bot,PetalBot,UptimeRobot,Pingdom,StatusCake,Better Uptime,Better Stack,Uptime Kuma,curl,wget,PostmanRuntime,python-requests,k6,JMeter,HeadlessChrome,Playwright'
WHERE NOT EXISTS (
    SELECT 1 FROM app_setting WHERE setting_key = 'internal_traffic_user_agents'
);
