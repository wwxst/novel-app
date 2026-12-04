SELECT 'TABLE|'||name FROM sqlite_master WHERE type='table' ORDER BY name;
SELECT 'INDEX|'||name||'|'||tbl_name FROM sqlite_master WHERE type='index' ORDER BY name;
SELECT 'VIEW|'||name FROM sqlite_master WHERE type='view';