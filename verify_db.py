import sqlite3
conn = sqlite3.connect('app/src/main/assets/BasermoSancionador.db')
cursor = conn.cursor()
cursor.execute('SELECT COUNT(*) FROM infraccion')
count = cursor.fetchone()[0]
new_codes = ['EA02.04', 'EA02.05', 'EA02.06', 'EA02.07', 'EA03.03']
print(f'Total infracciones: {count}')
for code in new_codes:
    cursor.execute('SELECT codigo, concepto, cuantia FROM infraccion WHERE codigo = ?', (code,))
    row = cursor.fetchone()
    if row:
        print(f'  {row[0]}: q={row[2]} - PRESENTE')
    else:
        print(f'  {code}: AUSENTE')
conn.close()
print('Database verification complete.')