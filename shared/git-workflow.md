# Git 分支协作规范
1. 长期分支
main：线上稳定生产分支，禁止直接提交
dev：开发主分支，功能开发完成后合并至此
2. 功能分支
feature/trip-generate：AI行程生成模块
feature/trip-manage：行程管理、导出模块
feature/strategy：攻略展示模块
3. 提交规范
小粒度迭代提交，commit 清晰标注功能、修改点
4. 合并流程
功能分支自测完成 → QA全量测试 → 合并dev分支
5. 上线要求
合并main前完整功能验证，Docker容器打包测试通过方可发布
