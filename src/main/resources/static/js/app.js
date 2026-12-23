document.querySelectorAll('button.danger').forEach(button => {
  button.form.addEventListener('submit', event => {
    if (!confirm('Delete this record permanently?')) event.preventDefault();
  });
});
const paymentForm = document.querySelector('#payment');
if (paymentForm) {
  const fields = paymentForm.elements;
  function matchCategory() {
    for (const option of fields.categoryId.options) {
      option.hidden = !!option.value && option.dataset.type !== fields.type.value;
      if (option.hidden && option.selected) fields.categoryId.value = '';
    }
  }
  fields.type.addEventListener('change', matchCategory);
  matchCategory();
}
