package com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

/**
 * 获取图片列表接口首个地址
 */
@Slf4j
public class GetImageFirstUrlApi {

    private GetImageFirstUrlApi() {
    }

    /**
     * 获取图片列表接口首个地址
     *
     * @param url 结果页地址
     * @return 图片列表接口地址
     */
    public static String getImageFirstUrl(String url) {
        try {
            Document document = Jsoup.connect(url)
                    .timeout(5000)
                    .get();
            Elements scriptElements = document.getElementsByTag("script");
            for (Element script : scriptElements) {
                String scriptContent = script.html();
                if (scriptContent.contains("\"firstUrl\"")) {
                    Pattern pattern = Pattern.compile("\"firstUrl\"\\s*:\\s*\"(.*?)\"");
                    Matcher matcher = pattern.matcher(scriptContent);
                    if (matcher.find()) {
                        return matcher.group(1).replace("\\/", "/");
                    }
                }
            }
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未找到图片列表地址");
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取图片列表首个地址失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "以图搜图失败");
        }
    }
}
