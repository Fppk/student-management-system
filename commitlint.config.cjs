/** commitlint 规则，与 docs/commit规范.md 及 AiGuard 一一对应。 */
module.exports = {
  extends: ['@commitlint/config-conventional'],
  rules: {
    'type-enum': [2, 'always', [
      'feat', 'fix', 'refactor', 'test', 'docs', 'style', 'chore', 'build', 'ci', 'init',
    ]],
    'scope-enum': [2, 'always', [
      'student', 'course', 'enrollment', 'system', 'init', 'common', 'web', 'db', 'ci', 'docs',
      'deps', 'home', 'ui', 'test',
    ]],
    'scope-empty': [1, 'never'],
    'subject-empty': [2, 'never'],
    'subject-full-stop': [2, 'never', '.'],
    'subject-case': [0],
    'header-max-length': [2, 'always', 72],
    'body-max-line-length': [1, 'always', 100],
    'footer-leading-blank': [1, 'always'],
    'trailer-exists': [0],
    'signed-off-by': [0],
  },
};
