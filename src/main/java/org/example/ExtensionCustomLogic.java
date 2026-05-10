package org.example;

import com.nandbox.bots.api.Nandbox;
import com.nandbox.bots.api.NandboxClient;
import com.nandbox.bots.api.data.*;
import com.nandbox.bots.api.inmessages.*;
import com.nandbox.bots.api.outmessages.*;
import com.nandbox.bots.api.util.*;
import com.nandbox.bots.api.test.*;

import net.minidev.json.*;
import net.minidev.json.parser.JSONParser;

import org.example.CallbackAdapter;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Properties;

public class ExtensionCustomLogic extends CallbackAdapter {
    private Nandbox.Api api;

    private static final String API_BASE_URL = "http://api.weatherapi.com/v1/";
    private static final String DEFAULT_BG_COLOR = "#E3F2FD";

    private volatile String weatherApiKey;

    public static void main(String[] args) throws Exception {
        String TOKEN = "";
        Properties properties = new Properties();
        try {
            FileInputStream input = new FileInputStream("token.properties");
            try {
                properties.load(input);
            } finally {
                input.close();
            }
            TOKEN = properties.getProperty("Token");
            System.out.println("Token: " + TOKEN);
        } catch (IOException e) {
            e.printStackTrace();
        }

        NandboxClient client = NandboxClient.get();
        client.connect(TOKEN, new ExtensionCustomLogic());
    }

    public ExtensionCustomLogic() {
        this.weatherApiKey = loadWeatherApiKey();
    }

    @Override
    public void onConnect(Nandbox.Api api) {
        this.api = api;
        if (this.weatherApiKey == null || this.weatherApiKey.trim().length() == 0) {
            this.weatherApiKey = loadWeatherApiKey();
        }
    }

    @Override
    public void onReceive(IncomingMessage incomingMsg) {
        if (incomingMsg == null || api == null) {
            return;
        }

        String chatId;
        String text;
        String reference;
        String userId;
        String appId;
        Integer chatSettings;

        try {
            if (incomingMsg.getChat() == null || incomingMsg.getFrom() == null) {
                return;
            }
            chatId = incomingMsg.getChat().getId();
            text = incomingMsg.getText();
            reference = Utils.getUniqueId();
            userId = incomingMsg.getFrom().getId();
            appId = incomingMsg.getAppId();
            chatSettings = incomingMsg.getChatSettings();
        } catch (Exception e) {
            return;
        }

        if (text == null) {
            return;
        }

        String trimmed = text.trim();
        if (trimmed.length() == 0) {
            return;
        }

        String lower = trimmed.toLowerCase();

        if (lower.equals("/help") || lower.equals("help")) {
            sendHelp(chatId, userId, chatSettings, appId);
            return;
        }

        if (lower.startsWith("/help/weather")) {
            sendWeatherHelp(chatId, userId, chatSettings, appId);
            return;
        }

        if (lower.startsWith("/weather")) {
            String location = extractArgument(trimmed);
            if (location == null || location.trim().length() == 0) {
                api.sendText(
                        chatId,
                        "Usage: /weather [location] - Fetches the current weather for the specified location.",
                        reference,
                        null,
                        userId,
                        0,
                        false,
                        chatSettings,
                        null,
                        null,
                        null,
                        appId
                );
                return;
            }
            if (weatherApiKey == null || weatherApiKey.trim().length() == 0) {
                api.sendText(
                        chatId,
                        "Weather service is not configured. Please set WeatherApiKey in token.properties.",
                        reference,
                        null,
                        userId,
                        0,
                        false,
                        chatSettings,
                        null,
                        null,
                        null,
                        appId
                );
                return;
            }

            api.sendText(
                    chatId,
                    "Fetching weather for " + location + "...",
                    reference,
                    null,
                    userId,
                    0,
                    false,
                    chatSettings,
                    null,
                    null,
                    null,
                    appId
            );

            try {
                WeatherResult result = fetchCurrentWeather(location);
                String msg = formatWeatherMessage(location, result);
                api.sendTextWithBackground(chatId, msg, DEFAULT_BG_COLOR, appId);
            } catch (Exception ex) {
                String ref2 = Utils.getUniqueId();
                api.sendText(
                        chatId,
                        "Unable to fetch weather right now. Please try again later.",
                        ref2,
                        null,
                        userId,
                        0,
                        false,
                        chatSettings,
                        null,
                        null,
                        null,
                        appId
                );
            }
            return;
        }

        api.sendText(
                chatId,
                "Commands available: /weather [location], /help/weather [location], /help",
                reference,
                null,
                userId,
                0,
                false,
                chatSettings,
                null,
                null,
                null,
                appId
        );
    }

    @Override
    public void onReceive(JSONObject obj) {
        if (obj == null) {
            return;
        }
        Object t = obj.get("type");
        if (t != null) {
            String type = String.valueOf(t);
            if ("message".equalsIgnoreCase(type) || "incomingMessage".equalsIgnoreCase(type) || "chat".equalsIgnoreCase(type)) {
                return;
            }
        }
    }

    @Override
    public void onClose() {
    }

    @Override
    public void onError() {
    }

    @Override
    public void onChatMenuCallBack(ChatMenuCallback chatMenuCallback) {
    }

    @Override
    public void onInlineMessageCallback(InlineMessageCallback inlineMsgCallback) {
    }

    @Override
    public void onMessagAckCallback(MessageAck msgAck) {
    }

    @Override
    public void onUserJoinedBot(User user) {
    }

    @Override
    public void onChatMember(ChatMember chatMember) {
    }

    @Override
    public void onChatAdministrators(ChatAdministrators chatAdministrators) {
    }

    @Override
    public void userStartedBot(User user) {
    }

    @Override
    public void onMyProfile(User user) {
    }

    @Override
    public void onProductDetail(ProductItemResponse productItem) {
    }

    @Override
    public void onCollectionProduct(GetProductCollectionResponse collectionProduct) {
    }

    @Override
    public void listCollectionItemResponse(ListCollectionItemResponse collections) {
    }

    @Override
    public void onUserDetails(User user, String appId) {
    }

    @Override
    public void userStoppedBot(User user) {
    }

    @Override
    public void userLeftBot(User user) {
    }

    @Override
    public void permanentUrl(PermanentUrl permenantUrl) {
    }

    @Override
    public void onChatDetails(Chat chat, String appId) {
    }

    @Override
    public void onInlineSearh(InlineSearch inlineSearch) {
    }

    @Override
    public void onBlackListPattern(Pattern pattern) {
    }

    @Override
    public void onWhiteListPattern(Pattern pattern) {
    }

    @Override
    public void onBlackList(BlackList blackList) {
    }

    @Override
    public void onDeleteBlackList(List_ak blackList) {
    }

    @Override
    public void onWhiteList(WhiteList whiteList) {
    }

    @Override
    public void onDeleteWhiteList(List_ak whiteList) {
    }

    @Override
    public void onScheduleMessage(IncomingMessage incomingScheduleMsg) {
    }

    @Override
    public void onWorkflowDetails(WorkflowDetails workflowDetails) {
    }

    @Override
    public void onCreateChat(Chat chat) {
    }

    @Override
    public void onMenuCallBack(MenuCallback menuCallback) {
    }

    private void sendHelp(String chatId, String userId, Integer chatSettings, String appId) {
        String reference = Utils.getUniqueId();
        String msg = "Commands available: /weather [location], /help/weather [location], /help";
        api.sendText(
                chatId,
                msg,
                reference,
                null,
                userId,
                0,
                false,
                chatSettings,
                null,
                null,
                null,
                appId
        );
    }

    private void sendWeatherHelp(String chatId, String userId, Integer chatSettings, String appId) {
        String reference = Utils.getUniqueId();
        String msg = "Usage: /weather [location] - Fetches the current weather for the specified location.";
        api.sendText(
                chatId,
                msg,
                reference,
                null,
                userId,
                0,
                false,
                chatSettings,
                null,
                null,
                null,
                appId
        );
    }

    private String extractArgument(String fullCommand) {
        if (fullCommand == null) {
            return null;
        }
        int idx = fullCommand.indexOf(' ');
        if (idx < 0) {
            return "";
        }
        return fullCommand.substring(idx + 1).trim();
    }

    private String loadWeatherApiKey() {
        Properties p = new Properties();
        try {
            FileInputStream input = new FileInputStream("token.properties");
            try {
                p.load(input);
            } finally {
                input.close();
            }
        } catch (IOException e) {
            return "";
        }
        String k = p.getProperty("WeatherApiKey");
        if (k == null || k.trim().length() == 0) {
            k = p.getProperty("key");
        }
        if (k == null) {
            k = "";
        }
        return k.trim();
    }

    private WeatherResult fetchCurrentWeather(String location) throws Exception {
        String encodedLocation = URLEncoder.encode(location, "UTF-8");
        String urlStr = API_BASE_URL + "current.json?key=" + URLEncoder.encode(weatherApiKey, "UTF-8") + "&q=" + encodedLocation + "&aqi=no";
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);

        int code = conn.getResponseCode();
        InputStream is;
        if (code >= 200 && code < 300) {
            is = conn.getInputStream();
        } else {
            is = conn.getErrorStream();
            if (is == null) {
                throw new IOException("HTTP " + code);
            }
        }

        String body;
        try {
            body = readAll(is);
        } finally {
            try {
                is.close();
            } catch (Exception ignored) {
            }
            conn.disconnect();
        }

        JSONParser parser = new JSONParser(JSONParser.MODE_PERMISSIVE);
        Object parsed = parser.parse(body);
        if (!(parsed instanceof JSONObject)) {
            throw new IOException("Unexpected response");
        }
        JSONObject root = (JSONObject) parsed;
        if (root.get("error") != null) {
            throw new IOException(String.valueOf(root.get("error")));
        }

        JSONObject loc = (JSONObject) root.get("location");
        JSONObject cur = (JSONObject) root.get("current");
        if (loc == null || cur == null) {
            throw new IOException("Missing fields");
        }

        String name = safeString(loc.get("name"));
        String region = safeString(loc.get("region"));
        String country = safeString(loc.get("country"));

        Double tempC = safeDouble(cur.get("temp_c"));
        Double feelsC = safeDouble(cur.get("feelslike_c"));
        Integer humidity = safeInt(cur.get("humidity"));
        Double windKph = safeDouble(cur.get("wind_kph"));

        String conditionText = "";
        Object condObj = cur.get("condition");
        if (condObj instanceof JSONObject) {
            conditionText = safeString(((JSONObject) condObj).get("text"));
        }

        WeatherResult res = new WeatherResult();
        res.name = name;
        res.region = region;
        res.country = country;
        res.tempC = tempC;
        res.feelsC = feelsC;
        res.humidity = humidity;
        res.windKph = windKph;
        res.conditionText = conditionText;
        return res;
    }

    private String formatWeatherMessage(String requestedLocation, WeatherResult r) {
        StringBuilder sb = new StringBuilder();
        sb.append("Weather for ");
        if (r != null && r.name != null && r.name.length() > 0) {
            sb.append(r.name);
            if (r.region != null && r.region.length() > 0) {
                sb.append(", ").append(r.region);
            }
            if (r.country != null && r.country.length() > 0) {
                sb.append(", ").append(r.country);
            }
        } else {
            sb.append(requestedLocation);
        }
        sb.append("\n");

        if (r != null) {
            if (r.conditionText != null && r.conditionText.length() > 0) {
                sb.append("Condition: ").append(r.conditionText).append("\n");
            }
            if (r.tempC != null) {
                sb.append("Temperature: ").append(format1(r.tempC)).append(" ").append("C").append("\n");
            }
            if (r.feelsC != null) {
                sb.append("Feels like: ").append(format1(r.feelsC)).append(" ").append("C").append("\n");
            }
            if (r.humidity != null) {
                sb.append("Humidity: ").append(r.humidity).append("%").append("\n");
            }
            if (r.windKph != null) {
                sb.append("Wind: ").append(format1(r.windKph)).append(" kph");
            }
        }

        return sb.toString().trim();
    }

    private String readAll(InputStream is) throws IOException {
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int r;
        while ((r = is.read(buf)) != -1) {
            sb.append(new String(buf, 0, r, "UTF-8"));
        }
        return sb.toString();
    }

    private String safeString(Object o) {
        if (o == null) {
            return "";
        }
        return String.valueOf(o);
    }

    private Double safeDouble(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number) {
            return new Double(((Number) o).doubleValue());
        }
        try {
            return new Double(Double.parseDouble(String.valueOf(o)));
        } catch (Exception e) {
            return null;
        }
    }

    private Integer safeInt(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number) {
            return new Integer(((Number) o).intValue());
        }
        try {
            return new Integer(Integer.parseInt(String.valueOf(o)));
        } catch (Exception e) {
            return null;
        }
    }

    private String format1(Double d) {
        if (d == null) {
            return "";
        }
        long scaled = Math.round(d.doubleValue() * 10.0);
        long whole = scaled / 10;
        long frac = Math.abs(scaled % 10);
        return String.valueOf(whole) + "." + String.valueOf(frac);
    }

    private static class WeatherResult {
        String name;
        String region;
        String country;
        Double tempC;
        Double feelsC;
        Integer humidity;
        Double windKph;
        String conditionText;
    }
}
