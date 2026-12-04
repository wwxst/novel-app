# Q3 复核回应（reader-spec）

- **问题**：Q3 指出 reader-spec 写「阅读器页脚 12sp」且缺少加载/错误态。核对结果：**页脚从未写 12sp**——spec v1 第 1 节即写「页码 14sp / 时间 14sp」；`12sp` 实际出现在**设置面板「字号值」`tv_text_size`**（`fqreader_layout_text_size_setting.xml`）与首末页/退出提示文案，两者是不同控件。资源 `fqreader_layout_reader_bottom_container.xml` L4 `tv_page_index textSize="14.0sp"` 与 spec 一致。
- **证据（资源 + 像素复算）**：12sp 数字 ink 高实测 23px（025 截图 "24"）；页脚时间 "15:29" ink 高 27px、页码 "1/8696" ink 高 29px（022 截图），27/23≈1.17=14/12 ⇒ **页脚 14sp 成立**。
- **修正**：spec 头部加 v2 修订记录；§1 增加像素复算与「12sp 易混淆控件」说明；新增 **§9 页面状态与边界交互**（`reader_loading`、`error_layout`+`CommonErrorView`+`enableRefreshWhenNetworkBetter=false` 手动重试、24dp/11dp/20dp 返回偏移、148/164dp 回弹与首末页 14sp 提示、下拉加书签默认关、上下模式底栏隐藏、护眼提醒）；§4.1/§7.5 明确选中胶囊 **#FAF2DE 为像素实测**、夜间主题 5/6/7 底色标 **「推断，待设备验证」**。
- **未解决**：加载动画样式、退出提示文案、夜间 5/6/7 底色、健康提醒阈值——均标注待设备验证，未用常识替代。
