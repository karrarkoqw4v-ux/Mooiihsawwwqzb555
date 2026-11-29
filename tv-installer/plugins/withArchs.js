// يبني للمعالجات الحقيقية فقط (ARM) ويحذف x86: يصغّر الـAPK فيُنقل أسرع إلى التلفزيون
const { withGradleProperties } = require('@expo/config-plugins');
module.exports = (config) =>
  withGradleProperties(config, (c) => {
    const set = (k, v) => { const i = c.modResults.findIndex((x) => x.type === 'property' && x.key === k); if (i >= 0) c.modResults[i].value = v; else c.modResults.push({ type: 'property', key: k, value: v }); };
    set('reactNativeArchitectures', 'armeabi-v7a,arm64-v8a');
    return c;
  });
