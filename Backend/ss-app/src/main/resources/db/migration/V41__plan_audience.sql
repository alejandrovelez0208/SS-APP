-- HU-03: la audiencia del plan vive en datos y es editable desde admin.
ALTER TABLE plan ADD COLUMN IF NOT EXISTS audience VARCHAR(20) NOT NULL DEFAULT 'INDEPENDENT';

UPDATE plan SET audience = 'AGENCY'
WHERE UPPER(code) IN ('AGENCY_3', 'AGENCY_8');

UPDATE plan SET audience = 'INDEPENDENT'
WHERE UPPER(code) IN ('FREE', 'PRO');
