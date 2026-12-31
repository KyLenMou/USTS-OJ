package top.hcode.hoj.pojo.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

@ApiModel(value = "比赛虚拟参赛状态信息")
@Data
@Accessors(chain = true)
public class ContestVpVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "VP场次ID")
    private Long id;

    @ApiModelProperty(value = "比赛ID")
    private Long cid;

    @ApiModelProperty(value = "有效状态：-1已预约待开赛，0进行中，1已结束")
    private Integer status;

    @ApiModelProperty(value = "VP开始时间")
    private Date startTime;

    @ApiModelProperty(value = "VP计划结束时间")
    private Date endTime;

    @ApiModelProperty(value = "提前结束时间")
    private Date actualEndTime;

    @ApiModelProperty(value = "比赛时长（秒）")
    private Long duration;

    @ApiModelProperty(value = "模拟封榜起始偏移秒数（未开启封榜为-1）")
    private Long sealOffsetSeconds;
}
