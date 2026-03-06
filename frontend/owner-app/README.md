# OneCommunity Owner Mini Program

## 开发方式
1. 打开微信开发者工具。
2. 选择 `frontend/owner-app` 作为项目目录。
3. AppID 可先使用 `touristappid` 本地调试。

## 当前已完成
- 小程序基础骨架：`app.js` / `app.json` / `app.wxss`
- 登录鉴权链路：
  - `pages/login/login` 微信授权登录页
  - `utils/storage.js` token 持久化
  - `utils/request.js` 自动携带 `Authorization` 请求头
  - `utils/request.js` 401 自动刷新 token（有 refreshToken 时）并重试一次
  - `utils/request.js` token 过期前 2 分钟静默预刷新
  - `utils/request.js` 兼容 `code/data` 与 `success/data` 两种后端响应包装
  - `utils/auth-guard.js` 页面登录守卫
- 核心页面：
  - `pages/home/home` 业主首页
  - `pages/notice/notice` 公告中心
  - `pages/notice-detail/notice-detail` 公告详情
  - `pages/workorder-submit/workorder-submit` 工单提交
  - `pages/workorder-list/workorder-list` 我的工单
  - `pages/workorder-detail/workorder-detail` 工单详情+处理进度
  - `pages/profile/profile` 个人中心
- 公共能力：
  - `utils/request.js` 请求封装
  - `services/notice.js` 公告服务
  - `services/workorder.js` 工单服务
  - `components/empty-state` 空态组件

## API 预留
- `POST /api/owner/auth/wechat/login`
- `POST /api/owner/auth/wechat/bind`
- `POST /api/owner/auth/refresh`
- `POST /api/admin/auth/wechat-code-login`（当前后端已存在，优先尝试）
- `POST /api/admin/auth/wechat-bind-mobile`（当前后端已存在，优先尝试）
- `GET /api/owner/notices`
- `GET /api/owner/notices/{id}`
- `GET /api/notices`（当前后端已存在，优先尝试）
- `GET /api/owner/work-orders`
- `POST /api/owner/work-orders`
- `GET /api/work-orders`（当前后端已存在，优先尝试）
- `POST /api/work-orders`（当前后端已存在，优先尝试）
- `POST /api/work-orders/attachments/upload`（当前后端已新增，MySQL BLOB 存储）
- `GET /api/work-orders/{id}/attachments?requesterId=...`（当前后端已新增，按工单查询附件）
- `GET /api/work-orders/attachments/{id}/content`（图片二进制读取）
- `GET /api/owner/work-orders/{id}`
- `GET /api/owner/work-orders/{id}/timeline`

接口失败将直接透出后端错误，便于定位真实链路问题。

说明：小程序提交工单时会同时上送 `imageUrls` 与 `attachmentIds`，后端创建工单后会把附件绑定到 `work_order_id`。
