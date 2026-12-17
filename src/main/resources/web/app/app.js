// 只有被 import 的依赖才会被打包（死代码消除），所以 htmx 要显式 import。
import 'htmx.org';
import Alpine from 'alpinejs';

window.Alpine = Alpine;
Alpine.start();
