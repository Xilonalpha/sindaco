const nav=document.getElementById('quick');
for(const button of nav.querySelectorAll('button[data-go]')) button.addEventListener('click',()=>{const target=document.getElementById(button.dataset.go);if(!target)return;target.hidden=false;target.tabIndex=-1;target.focus();target.scrollIntoView({block:'start'});});
