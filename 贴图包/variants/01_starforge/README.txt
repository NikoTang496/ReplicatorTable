星核祭坛 · 宝石与鎏金

正面、背面、顶面和底面贴图复制到 assets/replicatortable/textures/block/。
侧面分左右两张：side_left=玩家从正面看左侧的星流导入纹样，side_right=右侧的星裂导出纹样；把两张都复制到同一 textures/block/ 目录。
将本目录 models/block/replicator_table.json 复制到 assets/replicatortable/models/block/，它把 east 绑定左侧、west 绑定右侧；blockstate 仍使用同一个 replicatortable:block/replicator_table 模型。
replicator_table_side.png 保留为旧单侧模型的兼容预览，不用于左右分纹配置。
左右两侧共享 X 形晶脉与中央星核主形态，顶部有向下收尖的暗色倒三角，四角用短暗色 L 形收边；背面左右角以短晶脉延伸到木嵌片。
