export function normalizeExtraFile(extraFile) {
  if (!extraFile || Object.keys(extraFile).length === 0) {
    return "";
  }
  const sorted = {};
  Object.keys(extraFile)
    .sort()
    .forEach((key) => {
      sorted[key] = extraFile[key];
    });
  return JSON.stringify(sorted);
}

export function createSpjCompileSnapshot(problem, judgeExtraFile) {
  return {
    judgeMode: (problem && problem.judgeMode) || "default",
    spjLanguage: (problem && problem.spjLanguage) || "",
    spjCode: (problem && problem.spjCode) || "",
    judgeExtraFile: normalizeExtraFile(judgeExtraFile),
  };
}

export function isSpjCompileSnapshotMatched(snapshot, problem, judgeExtraFile) {
  if (!snapshot || !problem) {
    return false;
  }
  return (
    snapshot.judgeMode === (problem.judgeMode || "default") &&
    snapshot.spjLanguage === (problem.spjLanguage || "") &&
    snapshot.spjCode === (problem.spjCode || "") &&
    snapshot.judgeExtraFile === normalizeExtraFile(judgeExtraFile)
  );
}

export function hasSpjConfigChanged(spjRecord, judgeModeRecord, problem, judgeExtraFile) {
  if (!problem) {
    return false;
  }
  const record = spjRecord || {};
  return (
    (record.spjLanguage || "") !== (problem.spjLanguage || "") ||
    (record.spjCode || "") !== (problem.spjCode || "") ||
    (record.judgeExtraFile || "") !== normalizeExtraFile(judgeExtraFile) ||
    (judgeModeRecord || "default") !== (problem.judgeMode || "default")
  );
}
