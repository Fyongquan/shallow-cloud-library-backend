use shallow_cloud_library;

alter table picture
    add column if not exists picColorPalette varchar(512) null comment '图片代表色列表（JSON 数组）';

update picture
set picColorPalette = json_array(picColor)
where picColor is not null
  and (picColorPalette is null or picColorPalette = '');
