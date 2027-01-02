package top.hcode.hoj.pojo.entity.contest;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("contest_vp")
@ApiModel(value = "ContestVp对象", description = "比赛虚拟参赛场次记录")
public class ContestVp implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int STATUS_NORMAL = 0;

    public static final int STATUS_EARLY_ENDED = 1;

    public static final int STATUS_ARCHIVED = 2;

    public static final int STATUS_CANCELLED = 3;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty(value = "VP场次主键ID")
    private Long id;

    @ApiModelProperty(value = "比赛ID")
    private Long cid;

    @ApiModelProperty(value = "用户UUID")
    private String uid;

    @ApiModelProperty(value = "VP开始时间")
    private Date startTime;

    @ApiModelProperty(value = "VP计划结束时间")
    private Date endTime;

    @ApiModelProperty(value = "0:正常(待开赛/进行中/自然结束), 1:手动提前结束, 2:重开归档, 3:未开赛取消预约")
    private Integer status;

    @ApiModelProperty(value = "手动提前结束或取消时的操作时间")
    private Date actualEndTime;

    @TableField(fill = FieldFill.INSERT)
    private Date gmtCreate;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date gmtModified;
}
