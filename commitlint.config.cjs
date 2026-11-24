/** commitlint 规则：保留基本语义校验，不设死板 scope 白名单，避免卡死许愿式开发。 */
module.exports = {
  extends: ['@commitlint/config-conventional'],
  rules: {
    'type-enum': [2, 'always', [
      'feat', 'fix', 'refactor', 'test', 'docs', 'style', 'chore', 'build', 'ci', 'init',
    ]],
    'scope-empty': [0],
    'subject-empty': [2, 'never'],
    'subject-full-stop': [2, 'never', '.'],
    'subject-case': [0],
    'header-max-length': [2, 'always', 100],
    'body-max-line-length': [0],
    'footer-leading-blank': [0],
    'trailer-exists': [0],
    'signed-off-by': [0],
  },
};
