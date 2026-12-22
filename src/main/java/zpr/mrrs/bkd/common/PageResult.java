package zpr.mrrs.bkd.common;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 分页结果，page 从 1 开始
 *
 * @param <T> 列表元素类型
 */
@Data
@AllArgsConstructor
public class PageResult<T> {

    /**
     * 当前页数据
     */
    private List<T> list;

    /**
     * 总条数
     */
    private long total;

    /**
     * 当前页码
     */
    private int page;

    /**
     * 每页条数
     */
    private int size;
}
