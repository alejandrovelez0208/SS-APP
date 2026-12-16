-- RF-03: video publico de perfil con moderacion.
CREATE TABLE IF NOT EXISTS profile_video (
    id                BIGSERIAL PRIMARY KEY,
    profile_id        BIGINT NOT NULL REFERENCES profile(id) ON DELETE CASCADE,
    url               VARCHAR(500) NOT NULL,
    storage_key       VARCHAR(255),
    moderation_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    rejection_reason  VARCHAR(255),
    duration_seconds  DOUBLE PRECISION NOT NULL,
    size_bytes        BIGINT NOT NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_profile_video_profile ON profile_video (profile_id);
CREATE INDEX IF NOT EXISTS idx_profile_video_status ON profile_video (moderation_status);
