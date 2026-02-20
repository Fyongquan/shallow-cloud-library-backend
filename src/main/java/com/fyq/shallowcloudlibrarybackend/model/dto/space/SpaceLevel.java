package com.fyq.shallowcloudlibrarybackend.model.dto.space;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 空间等级信息
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpaceLevel implements Serializable {

    private static final long serialVersionUID = -1L;

    private Integer value;

    private String text;

    private Long maxCount;

    private Long maxSize;
}
