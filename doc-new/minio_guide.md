# MinIO 对象存储本地部署与使用指南

本指南详细记录了如何在本地或 CentOS 7 服务器上部署 **MinIO** 对象存储服务，并将其接入 **若依（欣叭智能）** 后台文件管理系统的完整步骤。

---

## 1. 部署方案一：使用 Docker 部署 (强烈推荐 🌟)

使用 Docker 部署最方便，且利于维护和升级。文件数据将永久挂载到您指定的 `/fs/minio/data` 目录。

### 1.1. 创建宿主机存储目录
```bash
mkdir -p /fs/minio/data
```

### 1.2. 启动 MinIO 容器
在终端中执行以下命令（拉取官方镜像并在后台运行，设置开机自启）：
```bash
docker run -d \
  --name minio \
  -p 8087:8087 \
  -p 9090:9090 \
  --restart always \
  -e "MINIO_ROOT_USER=xinba" \
  -e "MINIO_ROOT_PASSWORD=Konyun@2018" \
  -v /fs/minio/data:/data \
  minio/minio server /data --console-address ":8087" --address ":9090"
```
> [!IMPORTANT]
> **新密码长度至少需要 8 位**，否则 MinIO 容器会启动失败。

### 1.3. 以后如何修改管理员账号密码？
直接在终端中停止并删除当前容器（挂载目录的数据绝对不会丢失），然后传入新密码重新运行即可：
```bash
  
docker stop minio
docker rm minio
# 2. 运行新容器（请注意最后面那个极其关键的 --address ":9091"）
docker run -d \
  --name minio \
  -p 8087:8087 \
  -p 9090:9090 \
  --restart always \
  -e "MINIO_ROOT_USER=xinba" \
  -e "MINIO_ROOT_PASSWORD=Konyun@2018" \
  -v /fs/minio/data:/data \
  minio/minio server /data --console-address ":8087" --address ":9090"
```

---

## 2. 部署方案二：物理机直接部署 (非 Docker 模式)

适用于不习惯使用 Docker，直接在 CentOS 7 物理机上以 Systemd 系统服务运行的场景。

### 2.1. 下载安装包并授权
```bash
wget https://dl.min.io/server/minio/release/linux-amd64/minio
chmod +x minio
mv minio /usr/local/bin/
```

### 2.2. 创建数据目录与配置文件
```bash
# 创建数据存储目录
mkdir -p /fs/minio/data

# 创建配置文件目录并编辑
vi /etc/default/minio
```
在 `/etc/default/minio` 中写入环境变量：
```env
MINIO_VOLUMES="/fs/minio/data"
MINIO_OPTS="--address :9000 --console-address :9090"
MINIO_ROOT_USER="xinba"
MINIO_ROOT_PASSWORD="Konyun@2018"
```

### 2.3. 配置 Systemd 系统自启服务
```bash
vi /etc/systemd/system/minio.service
```
写入系统服务配置内容：
```ini
[Unit]
Description=MinIO
Documentation=https://docs.min.io
Wants=network-online.target
After=network-online.target

[Service]
Type=simple
EnvironmentFile=/etc/default/minio
ExecStart=/usr/local/bin/minio server $MINIO_OPTS $MINIO_VOLUMES
Restart=always
LimitNOFILE=65536

[Install]
WantedBy=multi-user.target
```

### 2.4. 激活并启动服务
```bash
systemctl daemon-reload
systemctl start minio
systemctl enable minio
systemctl status minio
```

---

## 3. 防火墙与网络端口开通 (极重要 ⚠️)

如果您的 CentOS 服务器启用了 `firewalld` 防火墙，请务必开通以下两个端口，否则外部浏览器将无法上传和访问文件。

```bash
# 开放 9000 端口（用于后端 API 上传与文件读取）
firewall-cmd --zone=public --add-port=9000/tcp --permanent

# 开放 9090 端口（用于您登录网页版管理控制台）
firewall-cmd --zone=public --add-port=9090/tcp --permanent

# 重新加载防火墙规则生效
firewall-cmd --reload
```

---

## 4. 初始化配置与桶（Bucket）创建

1.  **登录控制台**：在浏览器打开 **`http://36.138.245.251:9090`**。
2.  **验证登录**：输入用户名 `xinba` 和密码 `Konyun@2018`。
3.  **创建存储桶**：
    *   在左侧菜单栏点击 **`Buckets`**（存储桶）。
    *   点击右上角的 **`Create Bucket`**。
    *   在 `Bucket Name` 处填写：**`xinba`**（小写字母）。
    *   点击保存。这个桶将作为系统保存头像、AI图片和知识库文件的唯一大仓库。

### 4.1. 设置桶为公开下载权限（极重要 ⚠️）

新版 MinIO 默认创建的所有桶都是私有（Private）的。即使在若依后台配置为“公开”，如果底层不修改，上传的图片直链访问时依然会报 `AccessDenied`（无法访问）。

**最快捷的解决方法（使用终端命令行一键设置）：**
如果您使用的是 Docker 部署，强烈推荐直接在服务器终端配置权限，免去在网页控制台中寻找设置项的烦恼。

1. **配置内置工具的登录信息**（使用刚才映射的 9090 端口和您的账号密码）：
```bash
docker exec minio mc alias set myminio http://127.0.0.1:9090 xinba Konyun@2018
```

2. **生产环境安全版配置：仅开放下载，严禁目录遍历（防数据泄露）**
（⚠️ 注意：不要使用官方内置的 `download` 策略，因为那会导致所有人都能查看您服务器上的目录文件列表。）
请直接复制整段并在服务器终端执行以下代码，它将生成并应用一份极其严谨的安全策略，仅允许文件被精确访问：

```bash
# 生成安全的自定义 JSON 策略文件
cat << 'EOF' > policy.json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": "*",
      "Action": ["s3:GetObject"],
      "Resource": ["arn:aws:s3:::xinba/*"]
    }
  ]
}
EOF

# 将策略推送到容器内部并应用
docker cp policy.json minio:/tmp/policy.json
docker exec minio mc anonymous set-json /tmp/policy.json myminio/xinba

# 清理临时文件
rm -f policy.json
docker exec minio rm -f /tmp/policy.json
```

执行完毕后，您就拥有了一个极致安全的桶权限：**外部只能通过精确的完整链接下载具体文件，任何尝试访问目录列表的行为都会被安全拦截！**

---

## 5. 对接若依（欣叭智能）后台配置

登录您的若依管理后台，进入 **系统管理 ➡️ 文件管理**。点击列表上方的 **`OSS配置`**（或配置管理）按钮，编辑对应的 `minio` 记录，填入以下具体数值：

| 配置项名称 | 推荐填写数值                       | 关键说明 |
| :--- |:-----------------------------| :--- |
| **配置名称** | `minio`                      | 标识名称 |
| **服务地址** | `http://36.138.245.251:9000` | ⚠️ 局域网访问请填写真实 IP，不要写 `127.0.0.1`，否则手机或别处访问图片会显示不出来。 |
| **自定义域名** | 可以为空                         | 若想做 CDN 或者是反向代理，可以填域名。 |
| **accessKey** | `xinba`                      | 您的 MinIO 管理员账号。 |
| **secretKey** | `Konyun@2018`                | 您的 MinIO 管理员密码。 |
| **桶名称** | `xinba`                      | 必须与您在控制台新建的存储桶名称保持完全一致。 |
| **权限桶类型** | `公开`                         | ⚠️ 必须设为“公开”，否则生成的图片、头像文件在页面会报 403 访问受限。 |
| **是否https** | `否`                          | 默认选择“否”。 |
