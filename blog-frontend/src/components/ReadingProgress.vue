<template>
<div class="mobile-reading-ui" data-mobile-reading-ui>
  <div class="mobile-reading-progress" role="progressbar" aria-label="阅读进度" aria-valuenow="0">
    <span class="mobile-reading-percentage" data-mobile-progress-text aria-hidden="true">0%</span>
  </div>
  <div class="mobile-reading-jumps" inert>
    <button class="mobile-reading-jump mobile-top-btn" type="button" aria-label="回到顶部">
      <span class="material-symbol" aria-hidden="true">arrow_upward</span>
    </button>
    <button class="mobile-reading-jump mobile-bottom-btn" type="button" aria-label="直达底部">
      <span class="material-symbol" aria-hidden="true">arrow_downward</span>
    </button>
  </div>
</div>
</template>
