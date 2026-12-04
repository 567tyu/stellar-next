"""一键部署模块社区后台：`python3 部署.py`

做四件事：
  1. 建数据目录和数据库（SQLite，不需要装任何东西）
  2. 生成或复用管理员令牌（第一次运行写进 module-community/data/admin_token.txt）
  3. 启动后台，监听所有网卡，手机同一个 Wi-Fi 就能连
  4. 把「手机里该填的地址」和「浏览器里审核的地址」直接打印出来

常用参数：
  python3 部署.py --port 8000          换端口
  python3 部署.py --host 0.0.0.0       换监听地址（默认监听所有网卡）
  python3 部署.py --token 自己定        指定管理员令牌
"""

import argparse
import os
import socket
import sys

ROOT = os.path.dirname(os.path.abspath(__file__))
COMMUNITY = os.path.join(ROOT, "module-community")
sys.path.insert(0, COMMUNITY)

import server as community  # noqa: E402  (在 sys.path 设置之后导入)


def lan_address():
    """这台机器在局域网里的地址，用来拼给手机看的地址。"""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as probe:
            probe.connect(("8.8.8.8", 80))
            return probe.getsockname()[0]
    except OSError:
        return "127.0.0.1"


def main():
    parser = argparse.ArgumentParser(description="部署 stellar 模块社区后台")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=8000)
    parser.add_argument("--token", default=None, help="管理员令牌，缺省时自动生成")
    args = parser.parse_args()

    # 数据库与目录：第一次运行时建出来，之后原样复用
    community.connect().close()

    if args.token:
        os.makedirs(community.DATA_DIR, exist_ok=True)
        with open(community.TOKEN_PATH, "w", encoding="utf-8") as handle:
            handle.write(args.token.strip())

    token = community.admin_token()
    address = lan_address() if args.host in ("0.0.0.0", "::") else args.host

    httpd = community.make_server(args.host, args.port)

    print("")
    print("  stellar 模块社区后台已启动")
    print("  ---------------------------------------------")
    print(f"  手机填写地址   http://{address}:{args.port}")
    print(f"  模块列表接口   http://{address}:{args.port}/api/modules")
    print(f"  后台审核页面   http://{address}:{args.port}/admin?token={token}")
    print("  ---------------------------------------------")
    print("  在应用里：发现模块 → 右上角「添加模块」→ 填上面的地址")
    print("  Ctrl+C 停止服务")
    print("")

    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("\n服务已停止")
    finally:
        httpd.server_close()


if __name__ == "__main__":
    main()
