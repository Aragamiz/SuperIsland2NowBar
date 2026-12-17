package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private TextView statusView;
    private Switch pushWatchSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startForegroundService(new Intent(this, RfcommServerService.class));

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 72, 40, 72);

        TextView title = new TextView(this);
        title.setText("SuperIsland2NowBar · 20s 双端同步模拟");
        title.setTextSize(18);
        root.addView(title);

        statusView = new TextView(this);
        statusView.setTextSize(14);
        statusView.setPadding(0, 10, 0, 14);
        root.addView(statusView);

        Switch autoForwardSwitch = new Switch(this);
        autoForwardSwitch.setText("自动转发真实超级岛到手表（推荐开启）");
        autoForwardSwitch.setChecked(SuperIslandListenerService.isAutoForwardEnabled(this));
        autoForwardSwitch.setPadding(0, 8, 0, 10);
        autoForwardSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            SuperIslandListenerService.setAutoForwardEnabled(this, isChecked);
            toast(isChecked ? "已开启自动转发真实超级岛" : "已暂停自动转发");
            refresh();
        });
        root.addView(autoForwardSwitch);

        pushWatchSwitch = new Switch(this);
        pushWatchSwitch.setText("20s 模拟 Demo 同时推送到手表");
        pushWatchSwitch.setChecked(true);
        pushWatchSwitch.setPadding(0, 4, 0, 16);
        root.addView(pushWatchSwitch);

        addBtn(root, "📡 蓝牙 Ping 测试", () -> {
            try {
                JSONObject obj = new JSONObject();
                obj.put("type", "ping");
                obj.put("ts", System.currentTimeMillis());
                RfcommServerService.sendJson(obj);
                toast("已发送 Ping");
            } catch (Exception ignored) {}
        });

        addBtn(root, "🔄 同步当前 17u 真实超级岛", () -> {
            SuperIslandListenerService.syncAllToWatch();
            toast("已触发真实超级岛同步");
        });

        addBtn(root, "🍔 美团外卖 · 20s 全程模拟 (4节点进度)", () -> startSim("meituan"));
        addBtn(root, "🚕 滴滴出行 · 20s 叫车→接驾 (含车牌京A·D8866)", () -> startSim("didi"));
        addBtn(root, "🧭 高德导航 · 20s 转向实时刷新 (3节点)", () -> startSim("amap"));
        addBtn(root, "📦 京东快递 · 20s 揽收→派送→取件码 (4节点)", () -> startSim("jd"));
        addBtn(root, "📮 淘宝/菜鸟 · 20s 运输→入库→驿站码 (4节点)", () -> startSim("taobao"));
        addBtn(root, "⏱ 时钟倒计时 · 20s 双端原生跳秒同步", () -> startSim("countdown"));

        addBtn(root, "⏹ 停止模拟并清除手机 + 手表测试岛", () -> {
            PhoneIslandDemo.stopAllAndClear(this, true);
            toast("已停止模拟并清除双端测试岛");
        });

        addBtn(root, "📄 导出手机端日志 (Download)", () -> {
            String path = FileLogger.exportToDownload(this);
            toast(path != null ? ("日志已保存: " + path) : "暂无日志");
        });

        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void startSim(String preset) {
        boolean pushWatch = pushWatchSwitch.isChecked();
        PhoneIslandDemo.startSimulation(this, preset, pushWatch);
        toast("已启动 20s 模拟 [" + preset + "]" + (pushWatch ? "（手机+手表同步）" : "（仅手机端）"));
    }

    private void addBtn(LinearLayout root, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(v -> {
            action.run();
            refresh();
        });
        root.addView(b);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String nlsState = SuperIslandListenerService.nlsConnected ? "已连接" : "未授权/未连接";
        statusView.setText("蓝牙状态: " + RfcommServerService.statusText
                + "\n通知监听: " + nlsState + " | 最近延迟: " + RfcommServerService.lastRttText
                + "\n自动转发: " + SuperIslandListenerService.forwardCount + " 次（最近: "
                + SuperIslandListenerService.lastForwardedSummary + "）");
    }
}
