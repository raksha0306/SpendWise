const colors = ['#107565','#6058c7','#ed9952','#447ca6','#cf5870','#82b7aa','#bf91dd','#c9b344'];
const inr = value => '₹' + Number(value).toLocaleString('en-IN');
function draw(id, type, labels, datasets) {
  const canvas = document.getElementById(id);
  if (!canvas) return;
  const pie = type === 'doughnut';
  new Chart(canvas, { type, data: { labels, datasets }, options: {
    responsive: true, maintainAspectRatio: false,
    scales: pie ? {} : {y: {beginAtZero:true, ticks:{callback:inr}}},
    plugins: {
      legend: {position:'bottom', display:type !== 'line'},
      tooltip: {callbacks:{label: ctx => (ctx.dataset.label || ctx.label) + ': ' + inr(ctx.raw)}}
    }
  }});
}
const months = historyData.map(p => p.month);
const expenses = historyData.map(p => p.expenses);
draw('pie','doughnut',Object.keys(spending),[{data:Object.values(spending),backgroundColor:colors}]);
draw('bars','bar',months,[
  {label:'Income',data:historyData.map(p=>p.income),backgroundColor:colors[0]},
  {label:'Expenses',data:expenses,backgroundColor:colors[2]}
]);
draw('trend','line',months,[{label:'Expenses',data:expenses,borderColor:colors[1],backgroundColor:'#6058c71a',fill:true}]);
