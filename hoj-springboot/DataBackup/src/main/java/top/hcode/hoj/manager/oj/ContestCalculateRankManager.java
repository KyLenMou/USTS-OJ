package top.hcode.hoj.manager.oj;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import top.hcode.hoj.dao.contest.ContestRecordEntityService;
import top.hcode.hoj.dao.group.GroupMemberEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestVp;
import top.hcode.hoj.pojo.entity.group.GroupMember;
import top.hcode.hoj.pojo.vo.ACMContestRankVO;
import top.hcode.hoj.pojo.vo.ContestAwardConfigVO;
import top.hcode.hoj.pojo.vo.ContestRecordVO;
import top.hcode.hoj.pojo.vo.OIContestRankVO;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @Author: Himit_ZH
 * @Date: 2022/3/11 20:11
 * @Description:
 */
@Component
public class ContestCalculateRankManager {

    @Resource
    private UserInfoEntityService userInfoEntityService;

    @Resource
    private RedisUtils redisUtils;

    @Resource
    private ContestRecordEntityService contestRecordEntityService;

    @Autowired
    private GroupMemberEntityService groupMemberEntityService;

    @Resource
    private ContestVpManager contestVpManager;

    public List<ACMContestRankVO> calcACMRank(boolean isOpenSealRank,
                                              boolean removeStar,
                                              Contest contest,
                                              String currentUserId,
                                              List<String> concernedList,
                                              List<Integer> externalCidList,
                                              boolean isContainsAfterContestJudge) {
        return calcACMRank(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                false,
                null,
                isContainsAfterContestJudge);
    }

    public List<ACMContestRankVO> calcACMRank(boolean isOpenSealRank,
                                              boolean removeStar,
                                              Contest contest,
                                              String currentUserId,
                                              List<String> concernedList,
                                              List<Integer> externalCidList,
                                              boolean isContainsAfterContestJudge,
                                              ContestVp activeRunningVp,
                                              Date replayNow,
                                              boolean includeVp) {
        return calcACMRankInternal(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                false,
                null,
                isContainsAfterContestJudge,
                activeRunningVp,
                replayNow,
                includeVp);
    }

    public List<OIContestRankVO> calcOIRank(Boolean isOpenSealRank,
                                            Boolean removeStar,
                                            Contest contest,
                                            String currentUserId,
                                            List<String> concernedList,
                                            List<Integer> externalCidList,
                                            Boolean isContainsAfterContestJudge) {
        return calcOIRank(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                false,
                null,
                isContainsAfterContestJudge);
    }

    public List<OIContestRankVO> calcOIRank(boolean isOpenSealRank,
                                            boolean removeStar,
                                            Contest contest,
                                            String currentUserId,
                                            List<String> concernedList,
                                            List<Integer> externalCidList,
                                            boolean isContainsAfterContestJudge,
                                            ContestVp activeRunningVp,
                                            Date replayNow,
                                            boolean includeVp) {
        return calcOIRankInternal(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                false,
                null,
                isContainsAfterContestJudge,
                activeRunningVp,
                replayNow,
                includeVp);
    }

    public List<ACMContestRankVO> calcACMRank(boolean isOpenSealRank,
                                              boolean removeStar,
                                              Contest contest,
                                              String currentUserId,
                                              List<String> concernedList,
                                              List<Integer> externalCidList,
                                              boolean useCache,
                                              Long cacheTime,
                                              boolean isContainsAfterContestJudge) {
        return calcACMRankInternal(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                useCache,
                cacheTime,
                isContainsAfterContestJudge,
                null,
                null,
                false);
    }

    private List<ACMContestRankVO> calcACMRankInternal(boolean isOpenSealRank,
                                                       boolean removeStar,
                                                       Contest contest,
                                                       String currentUserId,
                                                       List<String> concernedList,
                                                       List<Integer> externalCidList,
                                                       boolean useCache,
                                                       Long cacheTime,
                                                       boolean isContainsAfterContestJudge,
                                                       ContestVp activeRunningVp,
                                                       Date replayNow,
                                                       boolean includeVp) {
        boolean isVpReplay = activeRunningVp != null;
        Date current = replayNow != null ? replayNow : new Date();
        boolean isMergedVpView = !isVpReplay
                && includeVp
                && !isOpenSealRank
                && (contestVpManager != null
                    ? contestVpManager.isContestVpEnabled(contest)
                    : (Objects.equals(contest.getStatus(), Constants.Contest.STATUS_ENDED.getCode())
                        && !Boolean.FALSE.equals(contest.getAllowVp())));

        List<ACMContestRankVO> orderResultList;
        if (isVpReplay) {
            long elapsedSec = contestVpManager.getElapsedSeconds(contest, activeRunningVp, current);
            long sealOffset = contestVpManager.getSealOffsetSeconds(contest);
            boolean isVpSealed = sealOffset >= 0 && elapsedSec >= sealOffset;
            Long minSealRankTime = isVpSealed ? sealOffset : null;
            Long maxSealRankTime = isVpSealed ? contest.getDuration() + 1L : null;
            orderResultList = getACMOrderRank(contest, isVpSealed, minSealRankTime, maxSealRankTime,
                    externalCidList, false, activeRunningVp, elapsedSec, false, current);
        } else if (isMergedVpView) {
            orderResultList = getACMOrderRank(contest, false, null, null,
                    externalCidList, isContainsAfterContestJudge, null, null, true, current);
        } else if (useCache) {
            String key;
            if (isContainsAfterContestJudge) {
                key = Constants.Contest.CONTEST_RANK_CAL_RESULT_CACHE.getName() + "_" + contest.getId();
            } else {
                key = Constants.Contest.CONTEST_RANK_CAL_RESULT_CACHE.getName() + "_contains_after_" + contest.getId();
            }
            orderResultList = (List<ACMContestRankVO>) redisUtils.get(key);
            if (orderResultList == null) {
                Long minSealRankTime = null;
                Long maxSealRankTime = null;
                if (isOpenSealRank) {
                    minSealRankTime = DateUtil.between(contest.getStartTime(), contest.getSealRankTime(), DateUnit.SECOND);
                    maxSealRankTime = contest.getDuration();
                }
                orderResultList = getACMOrderRank(contest, isOpenSealRank, minSealRankTime, maxSealRankTime,
                        externalCidList, isContainsAfterContestJudge, null, null, false, current);
                redisUtils.set(key, orderResultList, cacheTime);
            }
        } else {
            Long minSealRankTime = null;
            Long maxSealRankTime = null;
            if (isOpenSealRank) {
                minSealRankTime = DateUtil.between(contest.getStartTime(), contest.getSealRankTime(), DateUnit.SECOND);
                maxSealRankTime = contest.getDuration();
            }
            orderResultList = getACMOrderRank(contest, isOpenSealRank, minSealRankTime, maxSealRankTime,
                    externalCidList, isContainsAfterContestJudge, null, null, false, current);
        }

        HashMap<String, Boolean> starAccountMap = starAccountToMap(contest.getStarAccount());

        Queue<ContestAwardConfigVO> awardConfigVoList = null;
        boolean isNeedSetAward = contest.getAwardType() != null && contest.getAwardType() > 0;
        if (removeStar) {
            orderResultList.removeIf(vo -> !Boolean.TRUE.equals(vo.getIsVp()) && starAccountMap.containsKey(vo.getUsername()));
            if (isNeedSetAward) {
                int officialCount = (int) orderResultList.stream().filter(e -> !Boolean.TRUE.equals(e.getIsVp())).count();
                awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), officialCount);
            }
        } else {
            if (isNeedSetAward) {
                if (contest.getAwardType() == 1) {
                    long count = orderResultList.stream()
                            .filter(e -> !Boolean.TRUE.equals(e.getIsVp()) && !starAccountMap.containsKey(e.getUsername()))
                            .count();
                    awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), (int) count);
                } else {
                    int officialCount = (int) orderResultList.stream().filter(e -> !Boolean.TRUE.equals(e.getIsVp())).count();
                    awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), officialCount);
                }
            }
        }

        List<ACMContestRankVO> currentUserTopList = new ArrayList<>();
        List<ACMContestRankVO> concernedTopList = new ArrayList<>();
        Set<String> concernedSet = new HashSet<>();
        if (!CollectionUtils.isEmpty(concernedList)) {
            for (String uid : concernedList) {
                if (!Objects.equals(uid, currentUserId)) {
                    concernedSet.add(uid);
                }
            }
        }

        int rankNum = 1;
        int len = orderResultList.size();
        ACMContestRankVO lastOfficialRankVo = null;
        ContestAwardConfigVO configVo = null;
        for (int i = 0; i < len; i++) {
            ACMContestRankVO currentACMRankVo = orderResultList.get(i);
            boolean isVpRow = Boolean.TRUE.equals(currentACMRankVo.getIsVp());
            if (!isVpRow && !removeStar && starAccountMap.containsKey(currentACMRankVo.getUsername())) {
                currentACMRankVo.setRank(-1);
                currentACMRankVo.setIsWinAward(false);
            } else {
                if (lastOfficialRankVo == null) {
                    currentACMRankVo.setRank(rankNum);
                } else if (Objects.equals(lastOfficialRankVo.getAc(), currentACMRankVo.getAc())
                        && lastOfficialRankVo.getTotalTime().equals(currentACMRankVo.getTotalTime())) {
                    currentACMRankVo.setRank(lastOfficialRankVo.getRank());
                } else {
                    currentACMRankVo.setRank(rankNum);
                }

                if (!isVpRow && isNeedSetAward && currentACMRankVo.getAc() > 0) {
                    if (configVo == null || configVo.getNum() == 0) {
                        if (!awardConfigVoList.isEmpty()) {
                            configVo = awardConfigVoList.poll();
                            currentACMRankVo.setAwardName(configVo.getName());
                            currentACMRankVo.setAwardBackground(configVo.getBackground());
                            currentACMRankVo.setAwardColor(configVo.getColor());
                            currentACMRankVo.setIsWinAward(true);
                            configVo.setNum(configVo.getNum() - 1);
                        } else {
                            isNeedSetAward = false;
                            currentACMRankVo.setIsWinAward(false);
                        }
                    } else {
                        currentACMRankVo.setAwardName(configVo.getName());
                        currentACMRankVo.setAwardBackground(configVo.getBackground());
                        currentACMRankVo.setAwardColor(configVo.getColor());
                        currentACMRankVo.setIsWinAward(true);
                        configVo.setNum(configVo.getNum() - 1);
                    }
                } else {
                    currentACMRankVo.setIsWinAward(false);
                }

                // VP 行仅展示对应的虚拟参考名次，不递增正式名次计数，避免挤占正式选手名次
                if (!isVpRow) {
                    lastOfficialRankVo = currentACMRankVo;
                    rankNum++;
                }
            }

            if (!StringUtils.isEmpty(currentUserId) && currentACMRankVo.getUid().equals(currentUserId)) {
                if (!isVpReplay || isVpRow) {
                    currentUserTopList.add(BeanUtil.copyProperties(currentACMRankVo, ACMContestRankVO.class).setIsPinned(true));
                }
            }
            if (concernedSet.contains(currentACMRankVo.getUid())) {
                concernedTopList.add(BeanUtil.copyProperties(currentACMRankVo, ACMContestRankVO.class).setIsPinned(true));
            }
        }

        List<ACMContestRankVO> topACMRankVoList = new ArrayList<>(currentUserTopList.size() + concernedTopList.size() + orderResultList.size());
        topACMRankVoList.addAll(currentUserTopList);
        topACMRankVoList.addAll(concernedTopList);
        topACMRankVoList.addAll(orderResultList);
        return topACMRankVoList;
    }

    private List<ACMContestRankVO> getACMOrderRank(Contest contest,
                                                   Boolean isOpenSealRank,
                                                   Long minSealRankTime,
                                                   Long maxSealRankTime,
                                                   List<Integer> externalCidList,
                                                   Boolean isContainsAfterContestJudge,
                                                   ContestVp activeRunningVp,
                                                   Long replayElapsedSec,
                                                   boolean includeAllValidVp,
                                                   Date now) {
        List<ContestRecordVO> officialRecords = contestRecordEntityService.getACMContestRecord(contest.getUid(),
                contest.getId(),
                externalCidList,
                contest.getStartTime());
        List<String> superAdminUidList = getSuperAdminUidList(contest.getGid());

        List<ContestRecordVO> combinedRecords = new ArrayList<>(officialRecords.size());
        for (ContestRecordVO record : officialRecords) {
            if (record.getVpId() != null) {
                continue;
            }
            if (superAdminUidList.contains(record.getUid())) {
                continue;
            }
            boolean isAfterContestJudge = record.getSubmitTime().getTime() >= contest.getEndTime().getTime();
            boolean isBeforeContestJudge = record.getSubmitTime().getTime() < contest.getStartTime().getTime();
            if (isBeforeContestJudge) {
                continue;
            }
            if (activeRunningVp != null) {
                if (isAfterContestJudge || record.getTime() == null || record.getTime() < 0 || record.getTime() > replayElapsedSec) {
                    continue;
                }
            } else if ((!isContainsAfterContestJudge || isOpenSealRank) && isAfterContestJudge) {
                continue;
            }
            combinedRecords.add(record);
        }

        // VP 记录有意不过滤超管与比赛创建者，允许管理员/出题人赛后体验 VP 且不影响正式榜名次、一血与奖项
        if (activeRunningVp != null) {
            List<ContestRecordVO> vpRecords = contestRecordEntityService.getVpACMContestRecord(
                    contest.getId(), activeRunningVp.getId(), replayElapsedSec, now);
            if (!CollectionUtils.isEmpty(vpRecords)) {
                combinedRecords.addAll(vpRecords);
            }
        } else if (includeAllValidVp) {
            List<ContestRecordVO> vpRecords = contestRecordEntityService.getVpACMContestRecord(
                    contest.getId(), null, contest.getDuration(), now);
            if (!CollectionUtils.isEmpty(vpRecords)) {
                combinedRecords.addAll(vpRecords);
            }
        }

        if (activeRunningVp != null || includeAllValidVp) {
            combinedRecords.sort(Comparator.comparing((ContestRecordVO r) -> r.getTime() != null ? r.getTime() : 0L)
                    .thenComparing(r -> r.getId() != null ? r.getId() : 0L));
        }

        List<ACMContestRankVO> result = new ArrayList<>();
        HashMap<String, Integer> participantMapIndex = new HashMap<>();
        int index = 0;
        HashMap<String, Long> firstACMap = new HashMap<>();

        for (ContestRecordVO contestRecord : combinedRecords) {
            boolean isVpRecord = contestRecord.getVpId() != null;
            boolean isAfterContestJudge = !isVpRecord
                    && contestRecord.getSubmitTime().getTime() >= contest.getEndTime().getTime();
            String participantKey = isVpRecord ? ("vp_" + contestRecord.getVpId()) : contestRecord.getUid();

            ACMContestRankVO acmContestRankVo;
            if (!participantMapIndex.containsKey(participantKey)) {
                acmContestRankVo = new ACMContestRankVO();
                acmContestRankVo.setRealname(contestRecord.getRealname())
                        .setAvatar(contestRecord.getAvatar())
                        .setSchool(contestRecord.getSchool())
                        .setGender(contestRecord.getGender())
                        .setUid(contestRecord.getUid())
                        .setUsername(contestRecord.getUsername())
                        .setNickname(contestRecord.getNickname())
                        .setIsVp(isVpRecord)
                        .setAc(0)
                        .setTotalTime(0L)
                        .setTotal(0);

                HashMap<String, HashMap<String, Object>> submissionInfo = new HashMap<>();
                acmContestRankVo.setSubmissionInfo(submissionInfo);

                result.add(acmContestRankVo);
                participantMapIndex.put(participantKey, index);
                index++;
            } else {
                acmContestRankVo = result.get(participantMapIndex.get(participantKey));
            }

            HashMap<String, Object> problemSubmissionInfo = acmContestRankVo.getSubmissionInfo().get(contestRecord.getDisplayId());
            if (problemSubmissionInfo == null) {
                problemSubmissionInfo = new HashMap<>();
                problemSubmissionInfo.put("errorNum", 0);
            }

            acmContestRankVo.setTotal(acmContestRankVo.getTotal() + 1);

            if (Boolean.TRUE.equals(isOpenSealRank) && isInSealTimeSubmission(minSealRankTime, maxSealRankTime, contestRecord.getTime())) {
                int tryNum = (int) problemSubmissionInfo.getOrDefault("tryNum", 0);
                problemSubmissionInfo.put("tryNum", tryNum + 1);
            } else {
                if ((Boolean) problemSubmissionInfo.getOrDefault("isAC", false)) {
                    continue;
                }

                if (contestRecord.getStatus().intValue() == Constants.Contest.RECORD_AC.getCode()) {
                    acmContestRankVo.setAc(acmContestRankVo.getAc() + 1);

                    boolean isFirstAC = false;
                    // 赛后合并查看(includeAllValidVp)时，VP记录不占用正式赛一血；进行中VP时间轴回放则正常参与模拟一血
                    boolean canCompeteFirstAc = activeRunningVp != null || (!isVpRecord && !isAfterContestJudge);
                    if (canCompeteFirstAc) {
                        Long time = firstACMap.getOrDefault(contestRecord.getDisplayId(), null);
                        if (time == null) {
                            isFirstAC = true;
                            firstACMap.put(contestRecord.getDisplayId(), contestRecord.getTime());
                        } else if (time.longValue() == contestRecord.getTime().longValue()) {
                            isFirstAC = true;
                        }
                    }

                    int errorNumber = (int) problemSubmissionInfo.getOrDefault("errorNum", 0);
                    problemSubmissionInfo.put("isAC", true);
                    problemSubmissionInfo.put("isFirstAC", isFirstAC);
                    problemSubmissionInfo.put("ACTime", contestRecord.getTime());
                    problemSubmissionInfo.put("errorNum", errorNumber);
                    if (isAfterContestJudge) {
                        problemSubmissionInfo.put("isAfterContest", true);
                    }

                    acmContestRankVo.setTotalTime(acmContestRankVo.getTotalTime() + errorNumber * 20 * 60 + contestRecord.getTime());
                } else if (contestRecord.getStatus().intValue() == Constants.Contest.RECORD_NOT_AC_PENALTY.getCode()) {
                    int errorNumber = (int) problemSubmissionInfo.getOrDefault("errorNum", 0);
                    problemSubmissionInfo.put("errorNum", errorNumber + 1);
                } else {
                    int errorNumber = (int) problemSubmissionInfo.getOrDefault("errorNum", 0);
                    problemSubmissionInfo.put("errorNum", errorNumber);
                }
            }
            acmContestRankVo.getSubmissionInfo().put(contestRecord.getDisplayId(), problemSubmissionInfo);
        }

        return result.stream()
                .sorted(Comparator.comparing(ACMContestRankVO::getAc, Comparator.reverseOrder())
                        .thenComparing(ACMContestRankVO::getTotalTime))
                .collect(Collectors.toList());
    }

    public List<OIContestRankVO> calcOIRank(boolean isOpenSealRank,
                                            boolean removeStar,
                                            Contest contest,
                                            String currentUserId,
                                            List<String> concernedList,
                                            List<Integer> externalCidList,
                                            boolean useCache,
                                            Long cacheTime,
                                            boolean isContainsAfterContestJudge) {
        return calcOIRankInternal(isOpenSealRank,
                removeStar,
                contest,
                currentUserId,
                concernedList,
                externalCidList,
                useCache,
                cacheTime,
                isContainsAfterContestJudge,
                null,
                null,
                false);
    }

    private List<OIContestRankVO> calcOIRankInternal(boolean isOpenSealRank,
                                                     boolean removeStar,
                                                     Contest contest,
                                                     String currentUserId,
                                                     List<String> concernedList,
                                                     List<Integer> externalCidList,
                                                     boolean useCache,
                                                     Long cacheTime,
                                                     boolean isContainsAfterContestJudge,
                                                     ContestVp activeRunningVp,
                                                     Date replayNow,
                                                     boolean includeVp) {
        boolean isVpReplay = activeRunningVp != null;
        Date current = replayNow != null ? replayNow : new Date();
        boolean isMergedVpView = !isVpReplay
                && includeVp
                && !isOpenSealRank
                && (contestVpManager != null
                    ? contestVpManager.isContestVpEnabled(contest)
                    : (Objects.equals(contest.getStatus(), Constants.Contest.STATUS_ENDED.getCode())
                        && !Boolean.FALSE.equals(contest.getAllowVp())));

        List<OIContestRankVO> orderResultList;
        if (isVpReplay) {
            long elapsedSec = contestVpManager.getElapsedSeconds(contest, activeRunningVp, current);
            long sealOffset = contestVpManager.getSealOffsetSeconds(contest);
            boolean isVpSealed = sealOffset >= 0 && elapsedSec >= sealOffset;
            long maxVisibleTime = isVpSealed ? (sealOffset - 1L) : elapsedSec;
            orderResultList = getOIOrderRank(contest, externalCidList, false, false, activeRunningVp, maxVisibleTime, false, current);
        } else if (isMergedVpView) {
            orderResultList = getOIOrderRank(contest, externalCidList, false, isContainsAfterContestJudge, null, null, true, current);
        } else if (useCache) {
            String key;
            if (isContainsAfterContestJudge) {
                key = Constants.Contest.CONTEST_RANK_CAL_RESULT_CACHE.getName() + "_score_submission_v2_contains_after_" + contest.getOiRankScoreType() + "_" + contest.getOiRankScoreTime() + "_" + contest.getId();
            } else {
                key = Constants.Contest.CONTEST_RANK_CAL_RESULT_CACHE.getName() + "_score_submission_v2_" + contest.getOiRankScoreType() + "_" + contest.getOiRankScoreTime() + "_" + contest.getId();
            }
            orderResultList = (List<OIContestRankVO>) redisUtils.get(key);
            if (orderResultList == null) {
                orderResultList = getOIOrderRank(contest, externalCidList, isOpenSealRank, isContainsAfterContestJudge, null, null, false, current);
                redisUtils.set(key, orderResultList, cacheTime);
            }
        } else {
            orderResultList = getOIOrderRank(contest, externalCidList, isOpenSealRank, isContainsAfterContestJudge, null, null, false, current);
        }

        HashMap<String, Boolean> starAccountMap = starAccountToMap(contest.getStarAccount());

        Queue<ContestAwardConfigVO> awardConfigVoList = null;
        boolean isNeedSetAward = contest.getAwardType() != null && contest.getAwardType() > 0;
        if (removeStar) {
            orderResultList.removeIf(vo -> !Boolean.TRUE.equals(vo.getIsVp()) && starAccountMap.containsKey(vo.getUsername()));
            if (isNeedSetAward) {
                int officialCount = (int) orderResultList.stream().filter(e -> !Boolean.TRUE.equals(e.getIsVp())).count();
                awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), officialCount);
            }
        } else {
            if (isNeedSetAward) {
                if (contest.getAwardType() == 1) {
                    long count = orderResultList.stream()
                            .filter(e -> !Boolean.TRUE.equals(e.getIsVp()) && !starAccountMap.containsKey(e.getUsername()))
                            .count();
                    awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), (int) count);
                } else {
                    int officialCount = (int) orderResultList.stream().filter(e -> !Boolean.TRUE.equals(e.getIsVp())).count();
                    awardConfigVoList = getContestAwardConfigList(contest.getAwardConfig(), contest.getAwardType(), officialCount);
                }
            }
        }

        List<OIContestRankVO> currentUserTopList = new ArrayList<>();
        List<OIContestRankVO> concernedTopList = new ArrayList<>();
        Set<String> concernedSet = new HashSet<>();
        if (!CollectionUtils.isEmpty(concernedList)) {
            for (String uid : concernedList) {
                if (!Objects.equals(uid, currentUserId)) {
                    concernedSet.add(uid);
                }
            }
        }

        int rankNum = 1;
        OIContestRankVO lastOfficialRankVo = null;
        ContestAwardConfigVO configVo = null;
        int len = orderResultList.size();
        for (int i = 0; i < len; i++) {
            OIContestRankVO currentOIRankVo = orderResultList.get(i);
            boolean isVpRow = Boolean.TRUE.equals(currentOIRankVo.getIsVp());
            if (!isVpRow && !removeStar && starAccountMap.containsKey(currentOIRankVo.getUsername())) {
                currentOIRankVo.setRank(-1);
                currentOIRankVo.setIsWinAward(false);
            } else {
                if (lastOfficialRankVo == null) {
                    currentOIRankVo.setRank(rankNum);
                } else if (lastOfficialRankVo.getTotalScore().equals(currentOIRankVo.getTotalScore())
                        && (Boolean.TRUE.equals(contest.getOiRankScoreTime())
                            ? Objects.equals(lastOfficialRankVo.getScoreTime(), currentOIRankVo.getScoreTime())
                            : lastOfficialRankVo.getTotalTime().equals(currentOIRankVo.getTotalTime()))) {
                    currentOIRankVo.setRank(lastOfficialRankVo.getRank());
                } else {
                    currentOIRankVo.setRank(rankNum);
                }

                if (!isVpRow && isNeedSetAward && currentOIRankVo.getTotalScore() > 0) {
                    if (configVo == null || configVo.getNum() == 0) {
                        if (!awardConfigVoList.isEmpty()) {
                            configVo = awardConfigVoList.poll();
                            currentOIRankVo.setAwardName(configVo.getName());
                            currentOIRankVo.setAwardBackground(configVo.getBackground());
                            currentOIRankVo.setAwardColor(configVo.getColor());
                            currentOIRankVo.setIsWinAward(true);
                            configVo.setNum(configVo.getNum() - 1);
                        } else {
                            isNeedSetAward = false;
                            currentOIRankVo.setIsWinAward(false);
                        }
                    } else {
                        currentOIRankVo.setAwardName(configVo.getName());
                        currentOIRankVo.setAwardBackground(configVo.getBackground());
                        currentOIRankVo.setAwardColor(configVo.getColor());
                        currentOIRankVo.setIsWinAward(true);
                        configVo.setNum(configVo.getNum() - 1);
                    }
                } else {
                    currentOIRankVo.setIsWinAward(false);
                }

                // VP 行仅展示对应的虚拟参考名次，不递增正式名次计数，避免挤占正式选手名次
                if (!isVpRow) {
                    lastOfficialRankVo = currentOIRankVo;
                    rankNum++;
                }
            }

            if (!StringUtils.isEmpty(currentUserId) && currentOIRankVo.getUid().equals(currentUserId)) {
                if (!isVpReplay || isVpRow) {
                    currentUserTopList.add(BeanUtil.copyProperties(currentOIRankVo, OIContestRankVO.class).setIsPinned(true));
                }
            }
            if (concernedSet.contains(currentOIRankVo.getUid())) {
                concernedTopList.add(BeanUtil.copyProperties(currentOIRankVo, OIContestRankVO.class).setIsPinned(true));
            }
        }

        List<OIContestRankVO> topOIRankVoList = new ArrayList<>(currentUserTopList.size() + concernedTopList.size() + orderResultList.size());
        topOIRankVoList.addAll(currentUserTopList);
        topOIRankVoList.addAll(concernedTopList);
        topOIRankVoList.addAll(orderResultList);
        return topOIRankVoList;
    }

    private List<OIContestRankVO> getOIOrderRank(Contest contest,
                                                 List<Integer> externalCidList,
                                                 Boolean isOpenSealRank,
                                                 Boolean isContainsAfterContestJudge,
                                                 ContestVp activeRunningVp,
                                                 Long maxVisibleTime,
                                                 boolean includeAllValidVp,
                                                 Date now) {
        List<ContestRecordVO> officialRecords;
        if (activeRunningVp != null) {
            officialRecords = contestRecordEntityService.getOIContestRecordUpToTime(contest, externalCidList, maxVisibleTime);
        } else {
            officialRecords = contestRecordEntityService.getOIContestRecord(contest,
                    externalCidList, isOpenSealRank, isContainsAfterContestJudge);
        }

        List<String> superAdminUidList = getSuperAdminUidList(contest.getGid());
        List<ContestRecordVO> combinedRecords = new ArrayList<>(officialRecords.size());

        for (ContestRecordVO record : officialRecords) {
            if (record.getVpId() != null) {
                continue;
            }
            if (superAdminUidList.contains(record.getUid())) {
                continue;
            }
            boolean isAfterContestJudge = record.getSubmitTime().getTime() >= contest.getEndTime().getTime();
            boolean isBeforeContestJudge = record.getSubmitTime().getTime() < contest.getStartTime().getTime();
            if (isBeforeContestJudge) {
                continue;
            }
            if (activeRunningVp != null) {
                if (isAfterContestJudge) {
                    continue;
                }
            } else if ((!isContainsAfterContestJudge || isOpenSealRank) && isAfterContestJudge) {
                continue;
            }
            combinedRecords.add(record);
        }

        // VP 记录有意不过滤超管与比赛创建者，允许管理员/出题人赛后体验 VP 且不影响正式榜名次与奖项
        if (activeRunningVp != null) {
            List<ContestRecordVO> vpRecords = contestRecordEntityService.getVpOIContestRecord(
                    contest, activeRunningVp.getId(), maxVisibleTime, now);
            if (!CollectionUtils.isEmpty(vpRecords)) {
                combinedRecords.addAll(vpRecords);
            }
        } else if (includeAllValidVp) {
            List<ContestRecordVO> vpRecords = contestRecordEntityService.getVpOIContestRecord(
                    contest, null, contest.getDuration(), now);
            if (!CollectionUtils.isEmpty(vpRecords)) {
                combinedRecords.addAll(vpRecords);
            }
        }

        List<OIContestRankVO> result = new ArrayList<>();
        HashMap<String, Integer> participantMapIndex = new HashMap<>();
        HashMap<String, String> indexKeyByVoRef = new HashMap<>();
        HashMap<String, HashMap<String, Integer>> participantMapTime = new HashMap<>();
        HashMap<String, HashMap<String, Long>> participantMapScoreTime = new HashMap<>();

        boolean isHighestRankScore = Constants.Contest.OI_RANK_HIGHEST_SCORE.getName().equals(contest.getOiRankScoreType());
        int index = 0;

        for (ContestRecordVO contestRecord : combinedRecords) {
            boolean isVpRecord = contestRecord.getVpId() != null;
            String participantKey = isVpRecord ? ("vp_" + contestRecord.getVpId()) : contestRecord.getUid();

            if (contestRecord.getStatus().equals(Constants.Contest.RECORD_AC.getCode())) {
                HashMap<String, Integer> pidMapTime = participantMapTime.get(participantKey);
                if (pidMapTime != null) {
                    Integer useTime = pidMapTime.get(contestRecord.getDisplayId());
                    if (useTime != null) {
                        if (contestRecord.getUseTime() != null && useTime > contestRecord.getUseTime()) {
                            pidMapTime.put(contestRecord.getDisplayId(), contestRecord.getUseTime());
                        }
                    } else {
                        pidMapTime.put(contestRecord.getDisplayId(), contestRecord.getUseTime());
                    }
                } else {
                    HashMap<String, Integer> tmp = new HashMap<>();
                    tmp.put(contestRecord.getDisplayId(), contestRecord.getUseTime());
                    participantMapTime.put(participantKey, tmp);
                }
            }

            OIContestRankVO oiContestRankVo;
            if (!participantMapIndex.containsKey(participantKey)) {
                oiContestRankVo = new OIContestRankVO();
                oiContestRankVo.setRealname(contestRecord.getRealname())
                        .setUid(contestRecord.getUid())
                        .setUsername(contestRecord.getUsername())
                        .setSchool(contestRecord.getSchool())
                        .setAvatar(contestRecord.getAvatar())
                        .setGender(contestRecord.getGender())
                        .setNickname(contestRecord.getNickname())
                        .setIsVp(isVpRecord)
                        .setTotalScore(0);

                HashMap<String, Integer> submissionInfo = new HashMap<>();
                oiContestRankVo.setSubmissionInfo(submissionInfo);

                result.add(oiContestRankVo);
                participantMapIndex.put(participantKey, index);
                indexKeyByVoRef.put(index + "", participantKey);
                index++;
            } else {
                oiContestRankVo = result.get(participantMapIndex.get(participantKey));
            }

            HashMap<String, Integer> submissionInfo = oiContestRankVo.getSubmissionInfo();
            Integer score = submissionInfo.get(contestRecord.getDisplayId());
            if (isHighestRankScore) {
                Integer currentScore = contestRecord.getScore();
                if (currentScore != null && (score == null || currentScore > score)) {
                    oiContestRankVo.setTotalScore(oiContestRankVo.getTotalScore() - (score == null ? 0 : score) + currentScore);
                    submissionInfo.put(contestRecord.getDisplayId(), currentScore);
                    participantMapScoreTime.computeIfAbsent(participantKey, key -> new HashMap<>())
                            .put(contestRecord.getDisplayId(), contestRecord.getFirstScoreTime());
                } else if (currentScore != null && currentScore.equals(score) && contestRecord.getFirstScoreTime() != null) {
                    participantMapScoreTime.computeIfAbsent(participantKey, key -> new HashMap<>())
                            .merge(contestRecord.getDisplayId(), contestRecord.getFirstScoreTime(), Math::min);
                }
            } else {
                if (contestRecord.getScore() != null) {
                    if (score != null) {
                        oiContestRankVo.setTotalScore(oiContestRankVo.getTotalScore() - score + contestRecord.getScore());
                    } else {
                        oiContestRankVo.setTotalScore(oiContestRankVo.getTotalScore() + contestRecord.getScore());
                    }
                }
                submissionInfo.put(contestRecord.getDisplayId(), contestRecord.getScore());
                if (contestRecord.getScore() != null) {
                    participantMapScoreTime.computeIfAbsent(participantKey, key -> new HashMap<>())
                            .put(contestRecord.getDisplayId(), contestRecord.getFirstScoreTime());
                }
            }
        }

        for (int i = 0; i < result.size(); i++) {
            OIContestRankVO oiContestRankVo = result.get(i);
            String participantKey = indexKeyByVoRef.get(i + "");
            HashMap<String, Integer> pidMapTime = participantMapTime.get(participantKey);
            int sumTime = 0;
            if (pidMapTime != null) {
                for (String key : pidMapTime.keySet()) {
                    Integer time = pidMapTime.get(key);
                    sumTime += time == null ? 0 : time;
                }
            }
            HashMap<String, Long> scoreTimes = participantMapScoreTime.get(participantKey);
            long scoreTime = scoreTimes == null ? 0L : scoreTimes.entrySet().stream()
                    .filter(entry -> entry.getValue() != null
                            && oiContestRankVo.getSubmissionInfo().get(entry.getKey()) != null
                            && oiContestRankVo.getSubmissionInfo().get(entry.getKey()) > 0)
                    .mapToLong(Map.Entry::getValue).max().orElse(0L);
            oiContestRankVo.setScoreTime(scoreTime);
            oiContestRankVo.setScoreTimeInfo(scoreTimes);
            oiContestRankVo.setTotalTime(sumTime);
            oiContestRankVo.setTimeInfo(pidMapTime);
        }

        Comparator<OIContestRankVO> comparator = Comparator.comparing(OIContestRankVO::getTotalScore, Comparator.reverseOrder());
        comparator = Boolean.TRUE.equals(contest.getOiRankScoreTime())
                ? comparator.thenComparing(OIContestRankVO::getScoreTime)
                : comparator.thenComparing(OIContestRankVO::getTotalTime);
        return result.stream().sorted(comparator).collect(Collectors.toList());
    }

    public List<String> getSuperAdminUidList(Long gid) {
        List<String> superAdminUidList = userInfoEntityService.getSuperAdminUidList();
        if (gid != null) {
            QueryWrapper<GroupMember> groupMemberQueryWrapper = new QueryWrapper<>();
            groupMemberQueryWrapper.eq("gid", gid).eq("auth", 5);
            List<GroupMember> groupRootList = groupMemberEntityService.list(groupMemberQueryWrapper);
            for (GroupMember groupMember : groupRootList) {
                superAdminUidList.add(groupMember.getUid());
            }
        }
        return superAdminUidList;
    }

    private boolean isInSealTimeSubmission(Long minSealRankTime, Long maxSealRankTime, Long time) {
        if (minSealRankTime == null || maxSealRankTime == null || time == null) {
            return false;
        }
        return time >= minSealRankTime && time < maxSealRankTime;
    }

    private HashMap<String, Boolean> starAccountToMap(String starAccountStr) {
        if (StringUtils.isEmpty(starAccountStr)) {
            return new HashMap<>();
        }
        JSONObject jsonObject = JSONUtil.parseObj(starAccountStr);
        List<String> list = jsonObject.get("star_account", List.class);
        HashMap<String, Boolean> res = new HashMap<>();
        if (list != null) {
            for (String str : list) {
                if (!StringUtils.isEmpty(str)) {
                    res.put(str, true);
                }
            }
        }
        return res;
    }

    private Queue<ContestAwardConfigVO> getContestAwardConfigList(String awardConfig, Integer awardType, Integer totalUser) {
        if (StringUtils.isEmpty(awardConfig)) {
            return new LinkedList<>();
        }
        JSONObject jsonObject = JSONUtil.parseObj(awardConfig);
        List<JSONObject> list = jsonObject.get("config", List.class);

        Queue<ContestAwardConfigVO> queue = new LinkedList<>();
        if (list == null) {
            return queue;
        }

        if (awardType == 1) {
            for (JSONObject object : list) {
                ContestAwardConfigVO configVo = JSONUtil.toBean(object, ContestAwardConfigVO.class);
                if (configVo.getNum() != null && configVo.getNum() > 0) {
                    int num = (int) (configVo.getNum() * 0.01 * totalUser);
                    if (num > 0) {
                        configVo.setNum(num);
                        queue.offer(configVo);
                    }
                }
            }
        } else {
            for (JSONObject object : list) {
                ContestAwardConfigVO configVo = JSONUtil.toBean(object, ContestAwardConfigVO.class);
                if (configVo.getNum() != null && configVo.getNum() > 0) {
                    queue.offer(configVo);
                }
            }
        }
        return queue;
    }
}
