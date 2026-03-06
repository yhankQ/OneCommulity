import {
  Alert,
  Button,
  Card,
  Divider,
  Form,
  Input,
  Space,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd';
import { LockOutlined, SafetyCertificateOutlined, WechatOutlined } from '@ant-design/icons';
import { useEffect, useState } from 'react';
import {
  getWechatAuthorizeUrl,
  passwordLogin,
  wechatBindMobile,
  wechatCodeLogin,
} from '../api/auth';
import type { AdminSession } from '../session';
import { saveSession } from '../session';

interface LoginPageProps {
  onLogin: (session: AdminSession) => void;
}

export function LoginPage({ onLogin }: LoginPageProps) {
  const [msgApi, contextHolder] = message.useMessage();
  const [pwdLoading, setPwdLoading] = useState(false);
  const [wechatLoading, setWechatLoading] = useState(false);
  const [bindLoading, setBindLoading] = useState(false);
  const [bindWechatOpenId, setBindWechatOpenId] = useState<string | null>(null);

  const [bindForm] = Form.useForm<{ mobile: string; password?: string }>();

  const finishLogin = (payload: {
    token: string;
    userId: number;
    name: string;
    role: string;
  }) => {
    saveSession(payload as any);
    onLogin({
      token: payload.token,
      userId: payload.userId,
      name: payload.name,
      role: payload.role,
    });
    msgApi.success('登录成功');
  };

  const handlePasswordLogin = async (values: { mobile: string; password: string }) => {
    setPwdLoading(true);
    try {
      const payload = await passwordLogin(values);
      finishLogin(payload);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setPwdLoading(false);
    }
  };

  const handleWechatAuthorize = async () => {
    setWechatLoading(true);
    try {
      const localState = `${Date.now()}${Math.floor(Math.random() * 1000)}`;
      const payload = await getWechatAuthorizeUrl(localState);
      window.location.href = payload.authUrl;
    } catch (error) {
      msgApi.error((error as Error).message);
      setWechatLoading(false);
    }
  };

  const handleBindMobile = async (values: { mobile: string; password?: string }) => {
    if (!bindWechatOpenId) return;
    setBindLoading(true);
    try {
      const payload = await wechatBindMobile({
        wechatOpenId: bindWechatOpenId,
        mobile: values.mobile,
        password: values.password,
      });
      finishLogin(payload);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setBindLoading(false);
    }
  };

  useEffect(() => {
    const search = new URLSearchParams(window.location.search);
    const code = search.get('code');
    const state = search.get('state');
    if (!code || !state) {
      return;
    }

    const run = async () => {
      setWechatLoading(true);
      try {
        const payload = await wechatCodeLogin({ code, state });
        if (payload.bindRequired) {
          setBindWechatOpenId(payload.wechatOpenId || null);
          msgApi.warning('该微信号未绑定账号，请输入手机号完成绑定');
        } else {
          finishLogin(payload);
        }
      } catch (error) {
        msgApi.error((error as Error).message);
      } finally {
        setWechatLoading(false);
        const newUrl = `${window.location.origin}${window.location.pathname}`;
        window.history.replaceState({}, document.title, newUrl);
      }
    };
    void run();
  }, []);

  return (
    <div className="login-page">
      {contextHolder}
      <Card className="login-card login-card-fancy" bordered={false}>
        <div className="login-shell">
          <section className="login-brand-panel" aria-label="平台介绍">
            <Tag color="green">OneCommunity</Tag>
            <Typography.Title level={2} className="login-main-title">
              物业管理平台
            </Typography.Title>
            <Typography.Paragraph type="secondary" className="login-subtitle">
              面向物业管理、工单协同、公告发布与服务评价的一体化后台。
            </Typography.Paragraph>
          </section>

          <section className="login-form-panel" aria-label="登录入口">
            <Typography.Title level={4} style={{ marginBottom: 6 }}>
              欢迎登录
            </Typography.Title>
            <Typography.Text type="secondary">请输入账号信息以继续</Typography.Text>
            <Divider />
            <Tabs
              className="login-tabs"
              items={[
                {
                  key: 'password',
                  label: '密码登录',
                  children: (
                    <Form layout="vertical" onFinish={handlePasswordLogin} autoComplete="off">
                      <Form.Item
                        label="手机号"
                        name="mobile"
                        rules={[{ required: true, message: '请输入手机号' }]}
                      >
                        <Input placeholder="例如 13800000000" />
                      </Form.Item>
                      <Form.Item
                        label="密码"
                        name="password"
                        rules={[{ required: true, message: '请输入密码' }]}
                      >
                        <Input.Password placeholder="请输入密码" />
                      </Form.Item>
                      <Button type="primary" htmlType="submit" block loading={pwdLoading}>
                        登录
                      </Button>
                    </Form>
                  ),
                },
                {
                  key: 'wechat',
                  label: '微信登录',
                  children: (
                    <Space direction="vertical" style={{ width: '100%' }} size={14}>
                      <Alert
                        type="info"
                        showIcon
                        message="点击后将跳转微信授权，授权成功自动返回本页。"
                      />
                      <Button
                        type="primary"
                        block
                        icon={<WechatOutlined />}
                        loading={wechatLoading}
                        onClick={handleWechatAuthorize}
                      >
                        微信授权登录
                      </Button>
                      {bindWechatOpenId && (
                        <Card size="small" title="绑定手机号">
                          <Form form={bindForm} layout="vertical" onFinish={handleBindMobile} autoComplete="off">
                            <Form.Item
                              label="手机号"
                              name="mobile"
                              rules={[{ required: true, message: '请输入手机号' }]}
                            >
                              <Input placeholder="输入系统内已存在的手机号" />
                            </Form.Item>
                            <Form.Item label="密码（可选）" name="password">
                              <Input.Password placeholder="可选，用于二次校验" />
                            </Form.Item>
                            <Button type="primary" htmlType="submit" block loading={bindLoading}>
                              绑定并登录
                            </Button>
                          </Form>
                        </Card>
                      )}
                    </Space>
                  ),
                },
              ]}
            />
          </section>
        </div>
      </Card>
    </div>
  );
}
