import { Button, Card, Form, Input, message, Select, Space, Typography, Upload } from 'antd';
import type { UploadFile } from 'antd/es/upload/interface';
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { summarizeOwnerImages } from '../../api/ai';
import { createWorkOrder, uploadWorkOrderAttachment } from '../../api/workOrder';
import type { WorkOrderCategory } from '../../api/types';
import { readSession } from '../../session';

const { Title, Text } = Typography;
const { TextArea } = Input;

const CATEGORY_OPTIONS: { label: string; value: WorkOrderCategory; desc: string }[] = [
  { label: '报修', value: 'REPAIR', desc: '设施设备故障维修' },
  { label: '投诉', value: 'COMPLAINT', desc: '服务投诉与建议' },
  { label: '咨询', value: 'CONSULT', desc: '业务咨询与了解' },
  { label: '其他', value: 'OTHER', desc: '其他事项' },
];

type SubmitFormValues = {
  category: WorkOrderCategory;
  contentText: string;
  locationText: string;
};

function toBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result || ''));
    reader.onerror = reject;
    reader.readAsDataURL(file);
  });
}

export function WorkOrderSubmitPage() {
  const navigate = useNavigate();
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [aiLoading, setAiLoading] = useState(false);
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [form] = Form.useForm<SubmitFormValues>();
  const session = readSession();
  const ownerId = session?.userId || 0;

  const handleSummarizeByImages = async () => {
    const imageFiles = fileList
      .map((item) => item.originFileObj)
      .filter((file): file is File => !!file)
      .slice(0, 4);

    if (!imageFiles.length) {
      msgApi.warning('请先上传至少一张图片');
      return;
    }
    if (imageFiles.some((file) => file.size > 3 * 1024 * 1024)) {
      msgApi.warning('单张图片建议不超过 3MB，以提高识别成功率');
    }

    setAiLoading(true);
    try {
      const imageDataUrls = await Promise.all(imageFiles.map((file) => toBase64(file)));
      const result = await summarizeOwnerImages({
        imageDataUrls,
        category: form.getFieldValue('category'),
        locationText: form.getFieldValue('locationText'),
        userHint: form.getFieldValue('contentText'),
      });
      form.setFieldValue('contentText', result.content || '');
      msgApi.success(`已生成描述（${result.providerCode} / ${result.modelName}）`);
    } catch (error) {
      msgApi.error((error as Error).message || 'AI识图总结失败');
    } finally {
      setAiLoading(false);
    }
  };

  const handleSubmit = async (values: SubmitFormValues) => {
    if (!ownerId) {
      msgApi.error('用户信息无效，请重新登录');
      return;
    }
    if (values.contentText.length < 10) {
      msgApi.warning('请详细描述问题，至少10个字');
      return;
    }
    if (!fileList.length) {
      msgApi.warning('请上传至少一张图片');
      return;
    }

    setLoading(true);
    try {
      const files = fileList
        .map((item) => item.originFileObj)
        .filter((file): file is File => !!file);
      const uploads = await Promise.all(files.map((file) => uploadWorkOrderAttachment(file, ownerId)));

      await createWorkOrder({
        ownerId,
        category: values.category,
        contentText: values.contentText,
        locationText: values.locationText,
        imageUrls: uploads.map((item) => item.url),
        attachmentIds: uploads.map((item) => item.attachmentId),
      });
      msgApi.success('提交成功');
      navigate('/owner/orders');
    } catch (error) {
      msgApi.error((error as Error).message || '提交失败，请稍后重试');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="work-order-submit">
      {contextHolder}
      <Card bordered={false} className="submit-card">
        <Title level={4}>我要报事</Title>
        <Text type="secondary">请先上传现场图片，再使用AI自动生成问题描述，可手动补充后提交</Text>

        <Form form={form} layout="vertical" onFinish={handleSubmit} className="submit-form">
          <Form.Item name="category" label="问题类型" rules={[{ required: true, message: '请选择问题类型' }]}>
            <Select placeholder="请选择问题类型">
              {CATEGORY_OPTIONS.map((opt) => (
                <Select.Option key={opt.value} value={opt.value}>
                  <div>
                    <div>{opt.label}</div>
                    <Text type="secondary" style={{ fontSize: 12 }}>
                      {opt.desc}
                    </Text>
                  </div>
                </Select.Option>
              ))}
            </Select>
          </Form.Item>

          <Form.Item name="locationText" label="位置" rules={[{ required: true, message: '请输入位置信息' }]}>
            <Input placeholder="例如：3号楼101室" />
          </Form.Item>

          <Form.Item
            name="contentText"
            label="详细描述"
            rules={[
              { required: true, message: '请描述问题' },
              { min: 10, message: '至少输入10个字符' },
            ]}
          >
            <TextArea rows={5} placeholder="请详细描述您遇到的问题..." showCount maxLength={500} />
          </Form.Item>

          <Form.Item label="上传图片（最多6张）" required>
            <Upload.Dragger
              beforeUpload={() => false}
              maxCount={6}
              listType="picture"
              accept="image/*"
              fileList={fileList}
              onChange={({ fileList: next }) => setFileList(next)}
            >
              <p className="ant-upload-drag-icon">+</p>
              <p className="ant-upload-text">点击或拖拽图片上传</p>
              <p className="ant-upload-hint">支持同时上传多张图片</p>
            </Upload.Dragger>
            <Space style={{ marginTop: 10 }}>
              <Button onClick={() => void handleSummarizeByImages()} loading={aiLoading}>
                AI识图总结到内容
              </Button>
            </Space>
          </Form.Item>

          <Form.Item>
            <Space style={{ width: '100%', justifyContent: 'center' }}>
              <Button onClick={() => navigate(-1)}>取消</Button>
              <Button type="primary" htmlType="submit" loading={loading}>
                提交
              </Button>
            </Space>
          </Form.Item>
        </Form>
      </Card>
    </div>
  );
}
