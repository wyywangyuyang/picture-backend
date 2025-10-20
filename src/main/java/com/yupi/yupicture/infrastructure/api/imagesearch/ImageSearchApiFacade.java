package com.yupi.yupicture.infrastructure.api.imagesearch;

import com.yupi.yupicture.infrastructure.api.imagesearch.model.ImageSearchResult;
import com.yupi.yupicture.infrastructure.api.imagesearch.sub.GetImageFirstUrlApi;
import com.yupi.yupicture.infrastructure.api.imagesearch.sub.GetImageListApi;
import com.yupi.yupicture.infrastructure.api.imagesearch.sub.GetImagePageUrlApi;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 使用设计模式将三个接口组合（门面模式）
 * @author wyy
 */
@Slf4j
public class ImageSearchApiFacade {

    /**
     * 图片搜索
     * @param imageUrl 图片地址
     * @return 图片搜索结果
     */
    public static List<ImageSearchResult> searchImage(String imageUrl) {
        String imagePageUrl = GetImagePageUrlApi.getImagePageUrl(imageUrl);
        String imageFirstUrl = GetImageFirstUrlApi.getImageFirstUrl(imagePageUrl);
        List<ImageSearchResult> imageList = GetImageListApi.getImageList(imageFirstUrl);
        return imageList;
    }
}
