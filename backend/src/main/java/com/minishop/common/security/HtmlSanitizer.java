package com.minishop.common.security;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 富文本 HTML 白名单清洗器：防御存储型 XSS（移除脚本、事件处理器、危险伪协议与非法资源链接）。
 */
public final class HtmlSanitizer {

    private static final String BASE_URI = "https://minishop.local";
    private static final Pattern SAFE_CLASS_PATTERN = Pattern.compile("^[a-zA-Z0-9_\\-\\s]+$");
    private static final Pattern SAFE_DIMENSION_PATTERN = Pattern.compile("^\\d{1,4}(?:px|%)?$");

    private static final Safelist RICH_TEXT_SAFELIST = new Safelist()
            .addTags(
                    "div", "p", "br", "span",
                    "h1", "h2", "h3", "h4", "h5", "h6",
                    "ul", "ol", "li",
                    "strong", "b", "em", "i", "u", "s", "del",
                    "blockquote", "hr",
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td",
                    "img", "a"
            )
            .addAttributes("div", "class")
            .addAttributes("p", "class")
            .addAttributes("span", "class")
            .addAttributes("h1", "class")
            .addAttributes("h2", "class")
            .addAttributes("h3", "class")
            .addAttributes("h4", "class")
            .addAttributes("h5", "class")
            .addAttributes("h6", "class")
            .addAttributes("ul", "class")
            .addAttributes("ol", "class")
            .addAttributes("li", "class")
            .addAttributes("table", "class")
            .addAttributes("th", "colspan", "rowspan")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("img", "src", "alt", "title", "width", "height", "class")
            .addAttributes("a", "href", "title", "target", "class")
            .addProtocols("a", "href", "http", "https")
            .addProtocols("img", "src", "http", "https")
            .addEnforcedAttribute("a", "rel", "noopener noreferrer")
            .preserveRelativeLinks(true);

    private HtmlSanitizer() {
    }

    /**
     * 对商品详情等富文本 HTML 执行严格白名单清洗。
     *
     * @param rawHtml 原始 HTML
     * @return 清洗后的安全 HTML；输入为 null 返回 null
     */
    public static String sanitize(String rawHtml) {
        if (rawHtml == null) {
            return null;
        }
        String trimmed = rawHtml.trim();
        if (trimmed.isEmpty()) {
            return "";
        }

        Document dirty = Jsoup.parseBodyFragment(trimmed, BASE_URI);
        Document clean = new Cleaner(RICH_TEXT_SAFELIST).clean(dirty);
        clean.outputSettings().prettyPrint(false).charset(StandardCharsets.UTF_8);

        for (Element img : clean.select("img")) {
            String src = img.attr("src").trim();
            if (!isSafeUrl(src)) {
                img.remove();
                continue;
            }
            img.attr("src", src);
            sanitizeDimension(img, "width");
            sanitizeDimension(img, "height");
        }

        for (Element anchor : clean.select("a")) {
            String href = anchor.attr("href").trim();
            if (!href.isEmpty()) {
                if (!isSafeUrl(href)) {
                    anchor.removeAttr("href");
                } else {
                    anchor.attr("href", href);
                }
            }
            String target = anchor.attr("target").trim();
            if (!target.isEmpty() && !"_blank".equals(target) && !"_self".equals(target)) {
                anchor.removeAttr("target");
            }
        }

        for (Element el : clean.select("[class]")) {
            String cls = el.attr("class").trim();
            if (cls.isEmpty() || !SAFE_CLASS_PATTERN.matcher(cls).matches()) {
                el.removeAttr("class");
            }
        }

        return clean.body().html();
    }

    private static boolean isSafeUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        for (int i = 0; i < url.length(); i++) {
            char c = url.charAt(i);
            if (c <= 0x1F || c == 0x7F) {
                return false;
            }
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return lower.length() > (lower.startsWith("https://") ? 8 : 7);
        }
        return url.startsWith("/") && !url.startsWith("//");
    }

    private static void sanitizeDimension(Element el, String attr) {
        if (!el.hasAttr(attr)) {
            return;
        }
        String val = el.attr(attr).trim();
        if (!SAFE_DIMENSION_PATTERN.matcher(val).matches()) {
            el.removeAttr(attr);
        }
    }
}
