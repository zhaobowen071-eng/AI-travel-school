# RESTful API 统一标准
1. 请求动词规范
GET：查询数据
POST：新增数据
PUT：全量更新数据
DELETE：删除数据
2. 统一返回JSON结构
{
  "code": 状态码,
  "msg": 提示信息,
  "data": 业务数据
}
3. AI行程接口固定入参
destination目的地、days出行天数、budget预算、people出行人群
4. AI强制返回纯JSON，结构固定包含day1/day2/day3，无Markdown、无自然文本；
5. 分页、列表、详情返回格式全局统一。
