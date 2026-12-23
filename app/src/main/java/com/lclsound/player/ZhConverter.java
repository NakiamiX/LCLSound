package com.lclsound.player;

import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import java.util.HashMap;

/**
 * Lightweight zero-dependency Traditional-to-Simplified Chinese UI converter.
 * Leaves song titles, artist names, album names, file paths, and LRC lyrics untouched
 * (any View tagged with TAG_NO_CONVERT is skipped automatically).
 * Original text/hint is cached per View so toggling Simplified -> Traditional is 100% lossless.
 */
public final class ZhConverter {
    public static final String TAG_NO_CONVERT = "no_zh_convert";

    // Unique resource-safe tag keys (high 0x7F range avoids collisions with framework IDs)
    private static final int KEY_ORIG_TEXT = 0x7E4C0101;
    private static final int KEY_ORIG_HINT = 0x7E4C0102;
    private static final int KEY_LAST_MODE = 0x7E4C0103;

    private static volatile boolean sEnabled = false;

    private static final String TRAD =
            "丟並亂佇佈佔併來係倆倉個們側偵偽備傢傳傷僅價優儲兒內兩冊凍別刪則剛創劃勁動務勢勵區協卻厭厲參員問啟單嗎嘆嘗嚴圍圓圖團執堅報場塊塢壓壞夠夾奪奮妳實審寫寬寵將專尋對" +
            "導尷屜層屬帳帶幀幹幾庫廠廣張強彈彌徑從復徹惡愛態慣慮慶憑憶應懲懶懷懸懾戰拋捨捲掃掙掛採揚換揮損搶摳撐擁擇擊擋擔據擠擬擴擺擾攔攜敗敘數斂斷時暫曉書會東條棄業極構槍" +
            "樂標樣機橢橫檔檢欄權欸歷歸殘殺毀氣決沒況淨淺減測湊準滅滯滾滿漸潔潤潰濾瀏災為無煙煩熱燈燻爍爭爾牽犧狀獎獨獲獻現環產畢畫異當疊瘋發監盤眾確碼礎禦種稱積穩竪競筆節範" +
            "篩簡簽籠籤糾紀約紅紋納純級細終組結絕絡給統經綠維網綴緊緒線緣編緩練緻縫縮縱總績繃織繞繪繼續纏罰義習翹聯聲職聽肅脈脹腦腳膠臉臨與興舉舊莊華蒼蓋蓮藍藝處號螢術衝補裝" +
            "裡製複見規視親覺覽觀觸訂計訊討訓記訪設許訴診註証評詞詢試話該詳誌認語誠誤說誰調談請論諧謂謝謹證識譜譯議護讀變讓豎貓負財貢貨貫責費貼資賓賣賦質賴贊跡蹤躍車軌軟軸較" +
            "載輔輕輩輪輯輸轉辦辭辯這連週進運過達違遙遞遠適遲遷選遺邁還邊邏鄰釋針鈕銀銳銷鋪鋸錄錨錯鍋鍵鎖鎮鏈鏡鏤鐘鑄鑑鑿長門閃閉開閒間閱閾關陣陳隊階際隨險隱隻雖雙雜雞離難雲" +
            "電靜響頁頂項順須預頓頗領頭頻顆題額顏願類顧顯風飯飲飽飾養餘饋馬駁駐駕駛驅驗驚驟體髮鬆鬥鬧魚鮮鯨鰭鳴麼點齊齒龍後裏臺於麵乾";

    private static final String SIMP =
            "丢并乱伫布占并来系俩仓个们侧侦伪备家传伤仅价优储儿内两册冻别删则刚创划劲动务势励区协却厌厉参员问启单吗叹尝严围圆图团执坚报场块坞压坏够夹夺奋你实审写宽宠将专寻对" +
            "导尴屉层属账带帧干几库厂广张强弹弥径从复彻恶爱态惯虑庆凭忆应惩懒怀悬慑战抛舍卷扫挣挂采扬换挥损抢抠撑拥择击挡担据挤拟扩摆扰拦携败叙数敛断时暂晓书会东条弃业极构枪" +
            "乐标样机椭横档检栏权诶历归残杀毁气决没况净浅减测凑准灭滞滚满渐洁润溃滤浏灾为无烟烦热灯熏烁争尔牵牺状奖独获献现环产毕画异当叠疯发监盘众确码础御种称积稳竖竞笔节范" +
            "筛简签笼签纠纪约红纹纳纯级细终组结绝络给统经绿维网缀紧绪线缘编缓练致缝缩纵总绩绷织绕绘继续缠罚义习翘联声职听肃脉胀脑脚胶脸临与兴举旧庄华苍盖莲蓝艺处号荧术冲补装" +
            "里制复见规视亲觉览观触订计讯讨训记访设许诉诊注证评词询试话该详志认语诚误说谁调谈请论谐谓谢谨证识谱译议护读变让竖猫负财贡货贯责费贴资宾卖赋质赖赞迹踪跃车轨软轴较" +
            "载辅轻辈轮辑输转办辞辩这连周进运过达违遥递远适迟迁选遗迈还边逻邻释针钮银锐销铺锯录锚错锅键锁镇链镜镂钟铸鉴凿长门闪闭开闲间阅阈关阵陈队阶际随险隐只虽双杂鸡离难云" +
            "电静响页顶项顺须预顿颇领头频颗题额颜愿类顾显风饭饮饱饰养余馈马驳驻驾驶驱验惊骤体发松斗闹鱼鲜鲸鳍鸣么点齐齿龙后里台于面干";

    private static final HashMap<Character, Character> MAP = new HashMap<>(TRAD.length() * 2);
    static {
        int n = Math.min(TRAD.length(), SIMP.length());
        for (int i = 0; i < n; i++) {
            MAP.put(TRAD.charAt(i), SIMP.charAt(i));
        }
    }

    private ZhConverter() {}

    public static void setEnabled(boolean enabled) {
        sEnabled = enabled;
    }

    public static boolean isEnabled() {
        return sEnabled;
    }

    /** Converts Traditional Chinese to Simplified Chinese if enabled; otherwise returns input as-is. */
    public static String tr(String input) {
        if (!sEnabled || input == null || input.isEmpty()) return input;
        return toSimplified(input);
    }

    /** Unconditionally converts Traditional Chinese to Simplified Chinese. */
    public static String toSimplified(String input) {
        if (input == null || input.isEmpty()) return input;
        StringBuilder sb = null;
        int len = input.length();
        for (int i = 0; i < len; i++) {
            char ch = input.charAt(i);
            Character mapped = MAP.get(ch);
            if (mapped != null) {
                if (sb == null) {
                    sb = new StringBuilder(len);
                    sb.append(input, 0, i);
                }
                sb.append(mapped.charValue());
            } else if (sb != null) {
                sb.append(ch);
            }
        }
        return sb != null ? sb.toString() : input;
    }

    /**
     * Sets a View's text from a canonical Traditional source string while keeping
     * bidirectional toggle cache exact (so folding/updating in Simplified mode
     * never corrupts the cached Traditional text when switching back).
     */
    public static void setText(TextView tv, CharSequence rawTrad) {
        if (tv == null) return;
        tv.setTag(KEY_ORIG_TEXT, rawTrad);
        tv.setTag(KEY_LAST_MODE, sEnabled);
        tv.setText(sEnabled ? tr(rawTrad) : rawTrad);
    }

    /** Converts a CharSequence preserving Spans when present. */
    public static CharSequence tr(CharSequence cs) {
        if (!sEnabled || cs == null || cs.length() == 0) return cs;
        if (cs instanceof Spannable) {
            String orig = cs.toString();
            String conv = toSimplified(orig);
            if (orig.equals(conv)) return cs;
            SpannableStringBuilder ssb = new SpannableStringBuilder(cs);
            for (int i = 0; i < orig.length(); i++) {
                char c1 = orig.charAt(i);
                char c2 = conv.charAt(i);
                if (c1 != c2) {
                    ssb.replace(i, i + 1, String.valueOf(c2));
                }
            }
            return ssb;
        }
        return toSimplified(cs.toString());
    }

    private static boolean isSkipped(View v) {
        Object tag = v.getTag();
        return TAG_NO_CONVERT.equals(tag);
    }

    /** Recursively updates a View tree between original Traditional and converted Simplified text. */
    public static void applyToViewTree(View root) {
        if (root == null || isSkipped(root)) return;
        boolean target = sEnabled;
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            Boolean lastMode = (Boolean) tv.getTag(KEY_LAST_MODE);
            CharSequence curText = tv.getText();
            CharSequence origText = (CharSequence) tv.getTag(KEY_ORIG_TEXT);

            if (target) {
                if (origText == null || (lastMode != null && !lastMode)) {
                    origText = curText;
                    tv.setTag(KEY_ORIG_TEXT, origText);
                } else if (curText != null && !curText.toString().equals(toSimplified(origText.toString()))) {
                    origText = curText;
                    tv.setTag(KEY_ORIG_TEXT, origText);
                }
                if (origText != null && origText.length() > 0) {
                    CharSequence conv = tr(origText);
                    if (curText == null || !conv.toString().equals(curText.toString())) {
                        tv.setText(conv);
                    }
                }
            } else if (origText != null && (lastMode == null || lastMode)) {
                if (curText == null || !origText.toString().equals(curText.toString())) {
                    tv.setText(origText);
                }
            }

            if (tv instanceof EditText) {
                EditText et = (EditText) tv;
                CharSequence curHint = et.getHint();
                CharSequence origHint = (CharSequence) et.getTag(KEY_ORIG_HINT);
                if (target) {
                    if (origHint == null || (lastMode != null && !lastMode)) {
                        origHint = curHint;
                        et.setTag(KEY_ORIG_HINT, origHint);
                    }
                    if (origHint != null && origHint.length() > 0) {
                        String convH = toSimplified(origHint.toString());
                        if (curHint == null || !convH.equals(curHint.toString())) {
                            et.setHint(convH);
                        }
                    }
                } else if (origHint != null && (lastMode == null || lastMode)) {
                    if (curHint == null || !origHint.toString().equals(curHint.toString())) {
                        et.setHint(origHint);
                    }
                }
            }
            tv.setTag(KEY_LAST_MODE, target);
        }

        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                applyToViewTree(vg.getChildAt(i));
            }
        }
    }
}
