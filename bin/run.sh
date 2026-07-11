#!/bin/bash

# ========================================================================
# Xinba AI 服务启动管理脚本 (交互菜单自适应版)
# ========================================================================

# Java应用的Jar包名称
APP_NAME="xinba-admin.jar"

# 脚本绝对路径所在目录
SCRIPT_DIR=$(cd $(dirname $0); pwd)

# ------------------------------------------------------------------------
# 1. 运行环境 Java 命令指定 (自适应检测同级绿色版 JDK 17)
# ------------------------------------------------------------------------
if [ -f "${SCRIPT_DIR}/jdk-17.0.10+7/bin/java" ]; then
    # 优先检测: 解压在脚本同级目录下的绿色版 JDK 17 
    JAVA_CMD="${SCRIPT_DIR}/jdk-17.0.10+7/bin/java"
    JAVA_MODE="同级绿色版 JDK 17"
elif [ -f "${SCRIPT_DIR}/../jdk-17.0.10+7/bin/java" ]; then
    # 兼容检测: 在 bin/ 子目录下运行脚本时，检测与 bin/ 同级目录的 JDK
    JAVA_CMD="${SCRIPT_DIR}/../jdk-17.0.10+7/bin/java"
    JAVA_MODE="父级绿色版 JDK 17"
else
    # 降级检测: 使用系统全局默认的 java 命令
    JAVA_CMD="java"
    JAVA_MODE="系统全局 Java"
fi

# ------------------------------------------------------------------------
# 2. 智能路径寻优逻辑 (自动兼容生产打包与开发调试环境)
# ------------------------------------------------------------------------
if [ -f "${SCRIPT_DIR}/${APP_NAME}" ]; then
    # 模式 1: 生产部署环境 (Jar包和运行脚本在同一个目录下)
    JAR_PATH="${SCRIPT_DIR}/${APP_NAME}"
    BASE_PATH="${SCRIPT_DIR}"
    DEPLOY_MODE="生产部署模式 (同级 Jar)"
elif [ -f "${SCRIPT_DIR}/xinba-admin/target/${APP_NAME}" ]; then
    # 模式 2: 源码工程根目录直接运行
    JAR_PATH="${SCRIPT_DIR}/xinba-admin/target/${APP_NAME}"
    BASE_PATH="${SCRIPT_DIR}"
    DEPLOY_MODE="源码开发模式 (根目录运行)"
elif [ -f "${SCRIPT_DIR}/../xinba-admin/target/${APP_NAME}" ]; then
    # 模式 3: 源码工程 bin/ 目录下运行
    JAR_PATH="${SCRIPT_DIR}/../xinba-admin/target/${APP_NAME}"
    BASE_PATH=$(cd "${SCRIPT_DIR}/.."; pwd)
    DEPLOY_MODE="源码开发模式 (bin 目录运行)"
else
    echo "========================================================================"
    echo ">>> 启动失败: 找不到目标包 ${APP_NAME} <<<"
    echo ">>> 请选择以下一种方式放置文件："
    echo "    1. 生产环境: 将打包好的 ${APP_NAME} 复制到与本脚本同级的目录下"
    echo "       (当前检测同级目录为: ${SCRIPT_DIR})"
    echo "    2. 开发环境: 确认已经在项目根目录执行过 'mvn clean package'"
    echo "========================================================================"
    exit 1
fi

# JVM 启动参数配置 (可根据服务器内存大小进行调整)
JVM_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=${BASE_PATH}/logs/oom.hprof"
# 激活的配置文件 (dev / test / prod)
ACTIVE_PROFILE="prod"

# 检查程序是否在运行
is_exist() {
    pid=$(ps -ef | grep "${APP_NAME}" | grep -v grep | awk '{print $2}')
    if [ -z "${pid}" ]; then
        return 1
    else
        return 0
    fi
}

# 启动服务
start() {
    is_exist
    if [ $? -eq 0 ]; then
        echo ">>> ${APP_NAME} 已经在运行中 (PID: ${pid}) <<<"
    else
        # 确保日志目录存在
        mkdir -p "${BASE_PATH}/logs"
        
        # 预先检查 JDK 版本是否符合 JDK 17 要求
        version_check=$(${JAVA_CMD} -version 2>&1 | awk -F '"' '/version/ {print $2}' | awk -F '.' '{print $1}')
        if [ ! -z "${version_check}" ] && [ "${version_check}" -lt 17 ]; then
            echo "========================================================================"
            echo ">>> 启动中断: 当前使用的 Java 版本过低 (${version_check}.x) <<<"
            echo ">>> 本服务基于 Spring Boot 3 构建，强制要求 JDK 17 或以上版本！ <<<"
            echo ">>> 解决方案："
            echo "    1. 检查服务器是否在与本脚本同级下解压了绿色版 JDK 17"
            echo "       (期望解压路径: ${SCRIPT_DIR}/jdk-17.0.10+7/)"
            echo "    2. 在服务器上安装 JDK 17（如：yum install java-17-openjdk -y）"
            echo "========================================================================"
            exit 1
        fi

        echo ">>> 检测到运行模式为: ${DEPLOY_MODE} <<<"
        echo ">>> 检测到 Java 引擎为: ${JAVA_MODE} (${JAVA_CMD}) <<<"
        echo ">>> 正在启动 ${APP_NAME} [激活环境: ${ACTIVE_PROFILE}] ... <<<"
        
        nohup ${JAVA_CMD} ${JVM_OPTS} -Dspring.profiles.active=${ACTIVE_PROFILE} -jar ${JAR_PATH} > ${BASE_PATH}/logs/stdout.log 2>&1 &
        
        # 等待启动检查
        sleep 3
        is_exist
        if [ $? -eq 0 ]; then
            echo ">>> ${APP_NAME} 启动成功 (PID: ${pid}) <<<"
            echo ">>> 标准输出日志路径: ${BASE_PATH}/logs/stdout.log <<<"
        else
            echo ">>> ${APP_NAME} 启动失败，请检查 ${BASE_PATH}/logs/stdout.log 寻求原因 <<<"
        fi
    fi
}

# 停止服务
stop() {
    is_exist
    if [ $? -eq 0 ]; then
        echo ">>> 正在停止 ${APP_NAME} (PID: ${pid}) ... <<<"
        kill -15 ${pid}
        
        # 循环等待进程退出
        for i in {1..10}
        do
            sleep 1
            is_exist
            if [ $? -eq 1 ]; then
                echo ">>> ${APP_NAME} 已优雅关闭 <<<"
                return 0
            fi
        done
        
        # 如果10秒内未退出，强制杀掉
        echo ">>> 进程未正常退出，正在执行强制关闭 (kill -9) ... <<<"
        kill -9 ${pid}
        echo ">>> ${APP_NAME} 已被强制终止 <<<"
    else
        echo ">>> ${APP_NAME} 未运行 <<<"
    fi
}

# 查看状态
status() {
    is_exist
    if [ $? -eq 0 ]; then
        echo ">>> ${APP_NAME} 正在运行中 (PID: ${pid}) <<<"
    else
        echo ">>> ${APP_NAME} 未运行 <<<"
    fi
}

# 重启服务
restart() {
    stop
    sleep 2
    start
}

# 交互式选择菜单
menu() {
    echo "========================================================================"
    is_exist
    if [ $? -eq 0 ]; then
        echo "       Xinba AI 服务启动管理菜单 [ 状态: 运行中 (PID: ${pid}) ]"
    else
        echo "       Xinba AI 服务启动管理菜单 [ 状态: 未运行 ]"
    fi
    echo "========================================================================"
    echo "  1. 🚀 启动服务 (start)"
    echo "  2. ⏹ 停止服务 (stop)"
    echo "  3. 🔄 重启服务 (restart)"
    echo "  4. 🔍 查看状态 (status)"
    echo "  0. ❌ 退出脚本"
    echo "========================================================================"
    read -p "请输入对应的操作编号 [1-4, 0]: " opt
    echo "------------------------------------------------------------------------"
    case "$opt" in
        1)
            start
            ;;
        2)
            stop
            ;;
        3)
            restart
            ;;
        4)
            status
            ;;
        0)
            echo ">>> 退出脚本 <<<"
            exit 0
            ;;
        *)
            echo ">>> 输入错误: 请输入 1, 2, 3, 4 或 0 <<<"
            echo ""
            menu
            ;;
    esac
}

# 脚本参数帮助提示 (仅用于命令行传错参时的指引)
usage() {
    echo "Usage: sh run.sh [start|stop|restart|status]"
    exit 1
}

# ------------------------------------------------------------------------
# 3. 路由选择 (支持命令行参数及无参交互式菜单两种模式)
# ------------------------------------------------------------------------
if [ -z "$1" ]; then
    # 场景 A: 没带任何参数运行，展示交互式菜单
    menu
else
    # 场景 B: 带了指令参数 (常用于CI/CD自动化运维)
    case "$1" in
        "start")
            start
            ;;
        "stop")
            stop
            ;;
        "status")
            status
            ;;
        "restart")
            restart
            ;;
        *)
            usage
            ;;
    esac
fi
