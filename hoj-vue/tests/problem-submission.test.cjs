// Run with node --test tests/problem-submission.test.cjs from hoj-vue.
const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const { parseComponent } = require('vue-template-compiler')
const { transformSync } = require('@babel/core')

const source = fs.readFileSync(require.resolve('../src/views/oj/problem/Problem.vue'), 'utf8')
const { code } = transformSync(parseComponent(source).script.content, {
  babelrc: false, configFile: false, plugins: ['@babel/plugin-transform-modules-commonjs']
})

function setup(api) {
  const dependencies = {
    vuex: { mapActions: () => ({}), mapGetters: () => ({}) },
    '@/common/api': api,
    '@/common/constants': {
      RULE_TYPE: { OI: 1 },
      JUDGE_STATUS_RESERVE: { Pending: 5, Compiling: 6, Judging: 7, ac: 0 }
    }
  }
  const timers = new Set()
  const context = {
    exports: {},
    require: name => dependencies[name] || {},
    setTimeout(fn) { timers.add(fn); return fn },
    clearTimeout(fn) { timers.delete(fn) }
  }
  vm.runInNewContext(code, context)
  const component = context.exports.default
  const page = Object.assign(component.data(), component.methods, {
    $route: { params: { problemID: 'A' } }, problemID: 'A', code: 'test',
    initProblemCodeAndSetting() {},
    init() { this.problemRequestId++; this.problemID = this.$route.params.problemID }
  })
  function switchProblem() {
    page.$route.params.problemID = 'B'
    component.watch.$route.call(page)
  }
  function tick() {
    assert.equal(timers.size, 1)
    const [fn] = timers
    timers.delete(fn)
    fn()
  }
  return { page, switchProblem, tick, timers }
}

test('a late verdict cannot mark the new problem AC or stop its polling', async () => {
  let resolve
  const { page, switchProblem, tick } = setup({
    getSubmission: () => new Promise(done => { resolve = done })
  })
  page.submissionId = 101
  page.checkSubmissionStatus()
  tick()
  switchProblem()
  page.submissionId = 102
  page.submitted = true
  page.checkSubmissionStatus()
  resolve({ data: { data: { submission: { status: 0 } } } })
  await Promise.resolve()
  assert.equal(page.result.status, 9)
  assert.equal(page.submitted, true)
  tick()
  resolve({ data: { data: { submission: { status: -1 } } } })
  await Promise.resolve()
  assert.equal(page.result.status, -1)
  assert.equal(page.submitted, false)
})

test('a late submit response cannot start polling on a different problem', async () => {
  let resolve
  const { page, switchProblem, timers } = setup({
    submitCode: () => new Promise(done => { resolve = done })
  })
  page.submitCode()
  switchProblem()
  resolve({ data: { data: { submitId: 101 } } })
  await Promise.resolve()
  assert.equal(page.submissionId, '')
  assert.equal(page.submitted, false)
  assert.equal(timers.size, 0)
})
