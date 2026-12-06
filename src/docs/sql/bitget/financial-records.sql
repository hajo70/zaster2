select category, date(ts), count(*)
from bitget_financial_records
group by category, date(ts)
order by category, date(ts) desc;
