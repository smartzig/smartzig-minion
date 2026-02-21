import { Layout, Menu } from 'antd'
import { Link, Outlet, useLocation } from 'react-router-dom'

const { Header, Content } = Layout

export default function App() {
  const location = useLocation()
  const selectedKey = location.pathname.startsWith('/activity-types')
    ? '/activity-types'
    : location.pathname.startsWith('/runs')
      ? '/runs'
      : '/activities'

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header style={{ display: 'flex', alignItems: 'center' }}>
        <Menu
          theme="dark"
          mode="horizontal"
          selectedKeys={[selectedKey]}
            items={[
            { key: '/activities', label: <Link to="/activities">Atividades</Link> },
            { key: '/runs', label: <Link to="/runs">Histórico de runs</Link> },
            { key: '/activity-types', label: <Link to="/activity-types">Tipos de atividade</Link> },
          ]}
          style={{ flex: 1, minWidth: 0 }}
        />
      </Header>
      <Content style={{ padding: 24 }}>
        <Outlet />
      </Content>
    </Layout>
  )
}
