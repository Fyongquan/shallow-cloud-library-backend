ALTER TABLE picture ADD COLUMN picColorPalette varchar(512) NULL COMMENT '图片代表色列表（JSON 数组）';

UPDATE picture 
SET picColorPalette = CONCAT('["', picColor, '"]')
WHERE picColor IS NOT NULL 
  AND (picColorPalette IS NULL OR picColorPalette = '' OR picColorPalette = '[]');